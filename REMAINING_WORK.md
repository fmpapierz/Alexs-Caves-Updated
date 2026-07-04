# Alex's Caves 26.2 multiloader — remaining work (Phase F tail + Phase D render)

This is the complete, actionable spec for everything left after this session. Every item below is
**gated on things a headless/autonomous run cannot do** — chiefly *running a Fabric client and
verifying entity render / collision / multipart in-game*. That is why they are specified here rather
than committed: implementing them blind would produce unverifiable code, which this port has
deliberately never done (every commit compiles and boots).

## State at handoff (branch `phase-f-multiloader`)
- **NeoForge:** content-complete, compiles, `runServer` → `Done`. THE deliverable is the sibling
  branch `port-26.2` (single-module NeoForge) — untouched safety net.
- **Fabric:** loads the mod, `AlexsCavesFabric` runs, ServiceLoader resolves all Fabric service impls,
  the first Fabric mixin (`AxeItemMixin`) applies cleanly, common data/assets load. Registers **no
  content yet** (243 tag "missing reference" errors) because blocks/items/entities still live in
  `:neoforge`. **That tag-error count is the migration's progress meter — it drops to 0 when content
  reaches `:common`.**
- **Done (6 platform services):** PLATFORM, REGISTRATION (all 18 registries), NETWORK (18 payloads),
  CHUNK_LOADING, ITEM_ABILITY, + strippable-block wiring (B). Citadel vendored 189→40 coupled files
  (animation/model/collision/BlockItemWithSupplier/IComandableMob). 120 game classes in `:common`.

## The core circular blocker
Moving the game **core** (registries + ~700 block/item/entity classes) to `:common` — which is what
makes Fabric have content — is blocked because those classes use loader-divergent NeoForge APIs, and
the Fabric replacements can't be verified until content runs on Fabric. Break it by knocking down the
subsystems below (NeoForge-green each), then moving the now-decoupled files with the compile-revert
loop, re-booting Fabric to watch tag errors fall.

## Remaining subsystems (priority order)

### 1. FluidType (10 files) — superclass-shaped, hard
`AcidFluidType`/`PurpleSodaFluidType extends net.neoforged.neoforge.fluids.FluidType`; `ACFluidRegistry`
registers them + uses `FluidType.Properties`, `SoundActions`. Fabric has no `FluidType` — fluid
behavior/rendering is `FluidVariantAttributes` + client `FluidRenderHandlerRegistry`, an entirely
different model.
- **Approach:** common `IFluidProperties`/`ACFluidData` (density/viscosity/light/fog/submerge sounds
  as plain data). NeoForge impl builds a `FluidType` from it; Fabric impl registers
  `FluidVariantAttributes` + a client `FluidRenderHandler`. The fluid *behavior* pieces AC overrides
  (fog, submerged rendering) need per-loader hooks. `SoundActions.BUCKET_*` → common enum + per-loader map.
- **Verify:** NeoForge boots + fluids render; Fabric fluids need a client (untestable headless).

### 2. Config (`ModConfigSpec`, 3 files) — needs a Fabric dependency
`ACServerConfig`/`ACClientConfig` build `net.neoforged.neoforge.common.ModConfigSpec`; ~78 read sites
via `COMMON_CONFIG.x.get()`.
- **Approach A (recommended):** add **Forge Config API Port (Fabric)** for 26.2 as a Fabric dependency
  — it reimplements the `net.neoforged.neoforge.common.ModConfigSpec` API on Fabric verbatim. Then move
  the config classes to `:common` with `ModConfigSpec` as a `compileOnly` there. If no 26.2 port exists
  yet, use **Approach B:** common `ConfigValue<T>` interface (`.get()` — the 78 read sites are unaffected),
  NeoForge impl = `ModConfigSpec`, Fabric impl = a small TOML-backed reader.
- **Verify:** both loaders load config file; NeoForge testable now, Fabric config load testable once it runs.

### 3. Remaining Citadel server systems (~15 files) — mixin/network-coupled
`server.tick.*` (tick-rate; syncs via Citadel `SyncClientTickRateMessage`), `server.entity.IDancesToJukebox`
(client→server `DanceJukeboxMessage`), `server.entity.pathfinding.raycoms.*` (16 files; pulls Citadel
`Citadel` logger, mixin `BlockBehaviourAccessor`, 2 net messages, `ServerLifecycleHooks.getCurrentServer`),
`server.generation.SurfaceRulesManager` + `server.world.ExpandedBiomes` (RUNTIME biome/surface injection).
- **Approach:** tick/dance → vendor + rewire their sync onto the F6 `Services.NETWORK` (vendor the 2-3
  Citadel payloads into `ACNetworkPayloads`). Pathfinding → vendor the package + its `BlockBehaviourAccessor`
  mixin (per loader) + a `Services.PLATFORM.getCurrentServer()` hook. SurfaceRules/ExpandedBiomes → do NOT
  vendor; NeoForge keeps real Citadel injection, Fabric needs Fabric Biome Modification API (`BiomeModifications`)
  — a real reimplementation.
- **Trap (proven this session):** any Citadel class an *instanceof* check reads at runtime
  (`CitadelEntityData`↔`ICitadelDataEntity` mixin, `SpecialRecipeInGuideBook`↔`GuiBasicBook`) breaks
  silently if vendored under a renamed package. Check `grep Citadel-source` before vendoring each.

### 4. Event bus (40 `@SubscribeEvent` handlers, 4 files) — gated on migration
`CommonEvents` (20 server) + `ClientEvents` (20 client). Each body references `:neoforge`-resident AC
classes (registries, mixin accessors, Citadel `ServerTickRateTracker`), so the logic can't compile in
`:common` until those move (items 1-3 + the core migration). ~10 events have **no Fabric callback**
(`LivingHealEvent`, `EntityEvent.Size`, `AnvilUpdateEvent`, `MobEffectEvent.*`, `EntityTickEvent`,
`FinalizeSpawnEvent`, `LivingChangeTargetEvent`, `EntityTravelToDimensionEvent`) → need Fabric mixins.
- **Approach:** after the core is in `:common`, extract each handler's logic to common methods (vanilla
  params + a cancel/result object for the cancellable ones); NeoForge bridge = thin `@SubscribeEvent`
  translators; Fabric bridge = Fabric callbacks where they exist (`ServerLivingEntityEvents`,
  `AttackEntityCallback`, `UseEntityCallback`, `ServerLifecycleEvents`, `ServerPlayConnectionEvents`,
  `UseItemCallback`) + hand-written mixins for the ~10 that don't.
- **Do LAST.** Attempting before the migration = won't compile; the Fabric mixins are untestable until
  the entities run.

### 5. PartEntity (12 files) — hardest; superclass + multipart integration
`ACMultipartEntity<T>` + all part classes `extend net.neoforged.neoforge.entity.PartEntity<T>`
(superclass). NeoForge's entity system drives multipart collision/raytrace/interaction via the parent's
`getParts()`. No per-loader superclass exists in Java; vendoring a custom `PartEntity` breaks NeoForge's
`instanceof net.neoforged...PartEntity` collision recognition.
- **Approach:** reimplement multipart integration on BOTH loaders via deep mixins (entity collision,
  ray-trace/`getEntity`, interaction, level tracking, and renderer part iteration), plus a common part
  base. Fabric has no multipart system at all — this is a from-scratch Fabric multipart implementation.
- **Verify:** requires a Fabric client spawning the boss entities (Tremorzilla/Hullbreaker/Sauropod/
  Magnetron/GossamerWorm/QuarrySmasher) and visually checking parts render + are hittable. **Do LAST,
  with Phase D.**

### 6. `@OnlyIn`/Dist (88 files) + Phase D render runtime wiring — the client half
`@OnlyIn(Dist.CLIENT)` is NeoForge-only; in `:common` client classes simply omit it (loaded client-side
only). The real work is **Phase D render**, not done on either loader: entity renderers/models'
`setupAnim` are `// TODO(26.2-render)` stubs; particles/GUI/shaders need the 26.2 submit-pipeline
(`RenderPipeline`s, `extractRenderState`). This is a large body of its own, and every step needs a
running **client** to see the result — inherently interactive, not autonomous.

## Honest bottom line
Items 1-3 can each be landed NeoForge-green in a focused session (Fabric halves compile; Fabric runtime
verified progressively as content lands). Items 4-6 are gated on 1-3 + the core migration + a **running,
interactive Fabric client**, and collectively are a multi-week effort. There is no autonomous/headless
path to a content-complete, rendering Fabric build — the verification loop is fundamentally in-game.
