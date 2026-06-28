# Alex's Caves — Multiloader Port: Assessment & Plan

> Generated assessment for converting Alex's Caves into a `common + neoforge + fabric` multiloader mod.
> Based on a 10-agent profiling pass over the official **1.21.1 NeoForge branch** (the realistic foundation).

## 0. Starting facts

| | |
|---|---|
| `main` branch | MC **1.20.1** · Forge 47.4.1 · Java 17 · ForgeGradle · single-loader (obsolete) |
| `1.21.1` branch | MC **1.21.1** · **NeoForge 21.1.86** · Java 21 · ModDevGradle · last commit 2026-04-26 |
| Scale | ~1,019 Java files · ~127k LOC · 1,866 asset JSON · 1,524 data JSON · 1,474 sounds · 37 shaders · 63 mixins |
| Hard dependency | **Citadel** (AlexModGuy's lib) — Forge/NeoForge-only, pulled as a local jar; **197 files import it** |
| "Minecraft 26.2" | **Not a real version.** Recommend targeting **1.21.1** to match the foundation. |

The maintainers already did the hard 1.20.1→1.21.1 + NBT→DataComponents migration on the `1.21.1` branch, so we inherit a modern codebase. **Base off `1.21.1`, not `main`.**

## 1. Executive summary

Porting to a shared-common multiloader layout is a **large, multi-month effort dominated by one external dependency, not by the mod's own code.** The NeoForge side of a multiloader split is **Medium**: registries, networking, mixins, ATs, events, and the entire resource tree are well-understood mechanical refactors into `common`, and most code already targets pure-vanilla Mojang APIs. The Fabric side is **XL**, and the single biggest risk is **Citadel**: it has no Fabric release and its animation framework is woven into *server-side* mob tick logic across ~720 call sites in 197 files — not a render-only dependency that can be quarantined client-side. Until Citadel is resolved (port / vendor / reimplement) **the Fabric build cannot compile at all**, so Fabric viability is gated entirely on that decision. Beyond Citadel there are ~12 genuine NeoForge-only surfaces with no clean Fabric path.

**Bottom line:** a modern NeoForge-only port is **L** and low-risk; a true Fabric+NeoForge multiloader port is **XL** with real feature-parity regression risk in entities, fluids, and rendering — and only makes sense if you commit to vendoring Citadel into `common`.

## 2. The Citadel problem (headline blocker)

Citadel is consumed as a *local file jar* (`../Citadel/build/libs/citadel-1.21.1-2.7.0.jar`) and is **not** confined to rendering:

- **Animation framework** (`Animation`, `IAnimatedEntity`, `AnimationHandler`) lives inside server mob tick logic: ~380 `getAnimation()`, ~256 `getAnimationTick()`, ~85 `setAnimation()` call sites; 78 files import `IAnimatedEntity`, 20 living entities implement it.
- **Server pathfinding** (`AdvancedPathNavigate`, raycoms A*) used by 10+ large mobs.
- **Tick-rate/time-dilation**, **`ICustomCollisions`**, **`LegSolver` IK**, **`IDancesToJukebox`**, plus client **`PostEffectRegistry`** post-processing shaders (irradiated / hologram / purple-witch), and `LightningRender`.
- Citadel installs **its own mixins** (collision, tick-rate) AC depends on transitively, plus networking helpers.

Because animation state lives in **common server logic**, Citadel classes must exist in the `common` module — they cannot be per-loader.

| Option | Means | Effort | Verdict |
|---|---|---|---|
| **A. Port Citadel to Fabric** | Sponsor/await an official multiloader Citadel, or fork+port the whole library | XL, **not owned by AC** | Cleanest long-term; don't bet the schedule on a third party |
| **B. Vendor a Citadel subset into `common`** | Copy needed classes (animation, LegSolver, raycoms pathfinder, models, post-effect mgr) under a renamed package; reproduce Citadel's mixins as AC-owned | **L–XL, owned** | **RECOMMENDED** — mostly self-contained Java |
| **C. Reimplement against vanilla** | Rewrite ~720 anim call sites against vanilla `AnimationState`, rebuild pathfinding/IK | Prohibitive | Rejected |

**Recommendation: Option B (vendor).** Must be decided **before** any other Fabric work — nothing in the entity subsystem compiles multiloader until Citadel's classes are in `common`. Mitigate fork-drift with a renamed package.

**Blunt viability statement:** Fabric is achievable *only* if you accept vendoring Citadel and the parity-test burden across all 54 mobs and the post-processing visual layer. If that's off the table, ship **NeoForge-only**.

## 3. Recommended target & architecture

**Target:** Minecraft **1.21.1** · NeoForge **21.1.86+** / Java 21 · Fabric Loader 0.16.x + Fabric API · **Architectury Loom + Architectury API** toolchain. Do **not** stack a MC version bump on the loader split — do the split on 1.21.1 first, bump MC later as an isolated phase.

**Module layout:**
```
settings.gradle  ->  include("common", "neoforge", "fabric")
common/   architectury-loom, no platform; vanilla + Architectury API + (vendored) Citadel
          ~90% of code: registries, packets, event LOGIC, entity/AI/model, worldgen,
          blocks/items, 60 of 63 mixins, the shared resource tree, the access widener
neoforge/ mods.toml, accesstransformer.cfg, enumextensions.json, NeoForge-only mixins,
          FluidType/AttachmentType/GLM impls, @SubscribeEvent delegates, JEI+Citadel (neoforge)
fabric/   fabric.mod.json + .accesswidener, enum-extension mixins, Fabric API callbacks,
          FluidVariant/Cardinal/Cloth impls, fabric-api + jei-fabric + (vendored) Citadel
```

**Cross-cutting abstractions:** Architectury `DeferredRegister` for registries · AT→Access Widener (1:1, watch SRG name remap) · 60 vanilla mixins in a common config (Loom builds both refmaps) · event bodies become common static methods (NeoForge `@SubscribeEvent` delegates, Fabric callbacks, ~23 no-callback events become common mixins) · Architectury `NetworkChannel` for the 16 packets · `ModConfigSpec` → Forge Config API Port or Cloth · single `@Mod` → common `init()` from thin per-loader entrypoints.

## 4. Subsystem breakdown

| # | Subsystem | Scale | Key loader-coupling | Fabric blocker? | Effort |
|---|---|---|---|---|---|
| 1 | Build / scaffold | 1→3 modules; 63 mixins; 46-line AT; 6 enum ext | ModDevGradle, mods.toml, enumextensions.json, AT | **Yes** (enum ext; Citadel coord) | M |
| 2 | Registries & lifecycle | 30 registers, ~1,400 holders | DeferredRegister/Holder, 5 NeoForge registries, FML lifecycle, TicketControllers | **Yes** | L |
| 3 | Network packets | 16 packets, ~30 send sites | Forge `SimpleChannel`/payload handlers | No | M |
| 4 | Game-bus events | 43 `@SubscribeEvent`, 5 manual posts | NeoForge/Citadel buses; ~23 events have no Fabric callback | **Yes** | XL |
| 5 | Entities / AI / Citadel | 231 entity files, 88 models, ~720 anim calls | **Citadel** (197 files), PartEntity, custom MobCategory | **Yes (hard)** | XL |
| 6 | Client render / shaders | 75 renderers, 68 particles, 8 core + 3 post | `IClientItemExtensions`, Citadel `PostEffectRegistry` | **Yes** | L |
| 7 | Worldgen | 51 features, 15 structures, 14 mixins, 6 biomes | Citadel `ExpandedBiomes`/`SurfaceRulesManager`, `TicketHelper` | **Yes** | L |
| 8 | Blocks/items/fluids/config | 32 blocks, 189 items, 2 fluids, 45 config vals | `FluidType`, `FluidInteractionRegistry`, `ModConfigSpec`, `ItemAbilities` | **Yes** | XL |
| 9 | Mixins / AT / attachments | 63 mixins, 47-line AT, 1 AttachmentType | `AttachmentType` (~11 files), 3 NeoForge mixins | Soft | L |
| 10 | Resources / datapack | 1,866 asset + 1,524 data JSON, 0 datagen | `forge:` pack keys, `neoforge:` biome predicates, GLMs | No (cost only) | M |

## 5. Hard blockers (no clean Fabric path)

1. **Citadel** — master blocker (§2). Decide first.
2. **Enum extensions** (4 Rarity + 2 MobCategory) — no Fabric equivalent; per-loader enum-extension mixins.
3. **`FluidType` + `FluidInteractionRegistry`** — acid/soda physics, fog, 21 interactions → full Fabric rewrite.
4. **`RegisterTicketControllers`/`TicketHelper`** (cave-map chunk forcing) — custom Fabric chunk-loading.
5. **Global Loot Modifiers** (7 GLM JSONs) — declarative → imperative `LootTableEvents.MODIFY`.
6. **`ItemAbilities`/`ToolActions`** (stripping, scrape, shield, rod-cast) — bespoke per-loader.
7. **`AttachmentType`** (magnetism, ~11 files) — Cardinal Components or custom mixin field.
8. **PartEntity multipart bosses** (Hullbreaker, Tremorzilla, GumWorm) — Fabric has no multipart system.
9. **Cross-mod `RenderLivingEvent` broadcast** (`WatcherRenderer`) — cannot reproduce on Fabric.

## 6. Open questions (need your decision)

- **Q1.** Is Fabric truly required, or is "26.2" really just a modern-NeoForge ask?
- **Q2.** Citadel strategy: **vendor** (recommended) / await-or-sponsor a Fabric port / reimplement?
- **Q3.** New Fabric dependencies acceptable? (Cardinal Components, Cloth/Forge-Config-Port, Architectury API)
- **Q4.** Confirm target **1.21.1** (or is a later 1.21.x mandated as a separate phase?)
- **Q5.** Parity bar — is some Fabric divergence acceptable (boss hitboxes, acid fog, cross-mod render compat, spawn caps)?
- **Q6.** Existing-world config migration shim needed when moving off `ModConfigSpec` TOML?

## 7. Phased plan (NeoForge-first — always keep a working build)

- **Phase 0 — Scaffold (M).** Three-module Architectury Loom layout; translate AT→access widener; split metadata; re-home JEI/Citadel per loader. *Exit:* empty 3-module project builds; NeoForge still runs unmodified mod; Fabric builds empty jar.
- **Phase 1 — Citadel vendoring (L–XL).** *(Gates all Fabric work.)* Vendor the needed Citadel subset into `common` under a renamed package; reproduce its mixins. *Exit:* `common` compiles with no `com.github.alexthe666` imports; NeoForge green.
- **Phase 2 — Common extraction, NeoForge-backed (XL — the bulk).** Move code to `common` subsystem-by-subsystem (resources → networking → worldgen → mixins → registries → blocks/items → render → events → entities); NeoForge keeps thin delegating shims. *Exit:* **NeoForge fully green & feature-complete with ~90% of code in `common` — a shippable modern NeoForge port.**
- **Phase 3 — Fabric compile (XL).** Implement every `@ExpectPlatform` service + per-loader mixin on Fabric (enum ext, event callbacks + 23 vanilla mixins, FluidVariant fluids, attachments, config, GLMs, biome/surface mixins, chunk task queue, ItemAbilities, render handlers, PartEntity). *Exit:* Fabric launches to menu; entities register; world loads.
- **Phase 4 — Fabric parity & regression (L–XL).** Behavioral parity across 54 mobs, fluids, post-processing, GLMs, surface rules, spawns, magnetism. *Exit:* documented parity matrix; accepted divergences signed off.
- **Phase 5 (optional) — MC version bump.** Only if a later 1.21.x is required; isolated effort after both loaders green.

## 8. Effort & recommendation

- **NeoForge-only modern port (Phases 0–2):** ~**2–3 months** for a green, shippable build — and it leaves ~90% of code already loader-neutral in `common`.
- **+ Fabric (Phases 1, 3, 4):** another ~**3–5 months**, highly sensitive to the Citadel-vendoring effort and parity bar.

**Recommendation:** Do the **NeoForge port now (Phases 0–2)** and gate Fabric behind an explicit go/no-go after Phase 2 — you get a shippable modern build immediately and lose nothing, since the scaffold is the same one Fabric needs. Greenlight Fabric only if (a) demand is real, (b) you commit to **vendoring Citadel**, and (c) you accept some Fabric-side divergence. If forced to pick one path, **NeoForge-only is the higher-value, lower-risk investment.**
