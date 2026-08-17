# Next session — finish the four unported features

Updated 2026-08-17. Branch `phase-g-fabric-port`, HEAD `86ef101a`.
All three modules compile green under `--rerun-tasks`. Both `:neoforge:runClient` and `:fabric:runClient` boot to
the main menu with zero missing textures and zero mixin failures.

**Last session was the first real in-game test pass** — the user worked `TEST_LIST.md` end to end on BOTH loaders
and reported ~25 issues. 20 commits fixed almost all of them. Four features remain unported, and **all four
already have patches written**; see below.

---

## START PROMPT — paste this to begin

> Continue the Alex's Caves 26.2 port on branch `phase-g-fabric-port`.
>
> Read `HANDOFF_NEXT_SESSION.md`, then `RENDER_BACKLOG.md`, then the memories `mc-262-api-drift-gotchas` (read
> the mixin section FIRST — it is the hard-won part) and `alexs-caves-262-port`.
>
> **Port the four remaining unported features, in parallel where you can:**
>
> 1. **The Watcher "bubble"** — the `alexscaves:watcher_perspective` post effect. This is the one the user asked
>    for by name. NEW WORK, no patch written yet.
> 2. **Item magnetism** — patch authored, deliberately not applied last session because it is the riskiest.
> 3. **JEI nuclear furnace category** — patch authored.
> 4. **Fabric rarity name colours** — patch authored.
>
> Patches 2–4 are saved in full at
> `(local tooling log)
> — one JSON object per line, the `patch` field of each `{"type":"result"}` entry. **Read them before
> re-investigating anything.**
>
> Then run both clients and give me a step-by-step test list for what changed.
>
> **Two rules that cost six bugs last session, do not relearn them:**
> `require = 1` on every new injection (this repo's NeoForge config sets `defaultRequire: 0`, which turns every
> wrong target into silence), and **a mixin compiling proves nothing — only a boot proves it applies.**
> `:fabric:runServer` reaching "Done" with the common config at `defaultRequire: 1` is the cheap batch proof.

---

## The four remaining features

### 1. Watcher post effect — the "bubble" (NEW WORK)

The user reports a "slight red flashing" during possession and expects a bubble. **The red flash is correct** —
`watcher_effect.png` is a 32x32 flat opaque dark red, byte-identical to 1.21.1, and the overlay restored in
`b5481e54` is working. The "bubble" is a **separate, still-unported feature**: the `alexscaves:watcher_perspective`
post-processing chain, which 1.21.1 drove from `ClientEvents#postRenderStage` (AFTER_SKY) via
`GameRenderer#loadEffect`. Its `watcher_blur.fsh` keeps the screen centre sharp and blends in a 15-radius blur
growing quadratically toward the edges, then blits through `ColorModulate [1.0, 0.6, 0.4, 1.0]` — a sharp middle
inside a warm blurred rim, on screen for the whole possession.

What the research already established:
- **The only blocker is `GameRenderer#setPostEffect(Identifier)`: `private` in vanilla, `public` in the
  NeoForge-patched jar.** Use an `@Invoker` (works on both) rather than a direct call — this is exactly the
  vanilla-vs-patched divergence that cost three attempts on the rainbounce hook.
- `clearPostEffect()` and `currentPostEffect()` are public in both.
- Chains load from `assets/<ns>/post_effect/<id>.json`, fragment shaders from `assets/<ns>/shaders/post/<name>.fsh`,
  and `PostPass` binds inputs as `samplerName + "Sampler"`. Vanilla's `spider.json` / `spiderclip.fsh` is a
  direct model for a two-input pass.
- The 1.21.1 chain's two `citadel:blur` passes map onto vanilla's own `minecraft:post/box_blur`, so **nothing here
  needs Citadel**. (Caveat already recorded: vanilla's `box_blur` is unusable from a mod when you need its UBOs —
  check whether this use hits that, and copy it with compile-time defines if so.)
- The old files still in the tree are pre-26.2 format: `assets/alexscaves/shaders/post/watcher_perspective.json`,
  `shaders/program/watcher_blur.{json,vsh,fsh}`.

### 2. Item magnetism — patch authored, NOT applied

Held back deliberately: it puts a new mixin on **`Entity#tick`** (every entity, every tick) with `@Shadow` on
private vanilla fields (`position`, `dimensions`), and **deletes `ItemEntityMixin`** — whose work is covered
because `ItemEntity.tick()` calls `super.tick()`, so keeping both would apply magnetism twice per tick.

The diagnosis is the valuable part: **Fabric has no magnetic entity layer at all.** `MagnetUtil.tickMagnetism` has
no caller there, nothing implements `MagneticEntityAccessor`, so every read is `Vec3.ZERO`. The only live force is
`MagnetBlockEntity.pushEntity` — a flat, unaccumulated `0.2`/tick impulse inside a one-block beam. That is exactly
why the user sees ingots "sometimes" attract and **several behave worse than one**: without the per-entity
accumulator (blend x0.9, decay to 8%) every source sums linearly instead of converging.

The third unguarded `MagneticEntityAccessor` cast (`MagnetUtil:71`) was already guarded in `399092b2` so this fix
cannot detonate it.

### 3. JEI nuclear furnace — patch authored

Confirmed in game: the category does not appear at all, because `AlexsCavesPlugin#registerRecipes` builds an
**empty** list and registers it, so JEI drops the category. 26.2 removed the client-side `RecipeManager` lookups.
The patch rewires it onto 26.2's network-synced `RecipeMap`. Also covers the empty output slot
(`SingleItemRecipe.result()` is protected), the `alex_meal` hiding, and the cave-map scroll subtype.

### 4. Fabric rarity colours — patch authored

NeoForge is fixed (`52429aba`) — its `Rarity` still takes a `UnaryOperator<Style>`, so sweet is real `0xFF8ACD`
pink and rainbow animates. Vanilla's `Rarity` carries only a `ChatFormatting`, so Fabric needs mixins at the three
places vanilla tints an item name (`ItemStack#getStyledHoverName`, `ItemStack#getDisplayName`,
`Hud#extractSelectedItemName`), selecting by item TAG so the ~15 `.rarity(...)` call sites stay untouched. The
patch includes the complete item lists for the four tag files — **the part most likely to be got wrong by hand.**
Colours are already shared in `ACRarityStyles`. Mixins must be Fabric-side only; NeoForge would double-style.

---

## Also open, lower priority

- **13 more culling boxes** were swept last session but `CorrodentTailEntity`'s remains genuinely dead code.
- **`ACArmorRenderProperties` (`:neoforge`) is now wholly dead** — registered with no `RegisterClientExtensionsEvent`,
  and its two NOTE markers claiming `HumanoidArmorLayerMixin` is "still stubbed" are stale. Delete or register it.
- **5 mixins still `:neoforge`-only** and needing real work, not a move: `EntityMixin`, `LivingEntityMixin`,
  `ItemEntityMixin` (all three are the magnetism patch), `AbstractMinecartMixin` (maglev + implements a duck),
  `NaturalSpawnerMixin`.
- **A cave map in a GLOW item frame** renders at ambient light. Same in 1.21.1 — a deliberate change, not a fix.
- `ClientProxy#preScreenRender` is now vestigial and could be deleted with its callers.

## Build and run

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava --rerun-tasks
./gradlew :neoforge:runClient      # run dir neoforge/run
./gradlew :fabric:runClient        # run dir fabric/runs/client
./gradlew :fabric:runServer        # the cheap mixin-batch proof: "Done (0.3s)!" + 0 mixin failures
```

Never `gradlew --stop` (machine rule — it kills other projects' running games); kill a stuck dev client by PID
after matching its command line to this project's path.

## Standing cautions — all paid for in this port

- **`require = 1` on every injection.** This repo's NeoForge config sets `injectors.defaultRequire: 0`, which
  turned four separate wrong targets into silence last session.
- **A mixin compiling proves nothing.** Only a boot proves it applies.
- **For anything `:neoforge`, read `minecraft-patched-<ver>-sources.jar`, not the vanilla jar.** NeoForge patches
  method BODIES to call its own overloads — `Entity#move` calls a 5-arg `restituteMovementAfterCollisions` while
  vanilla's 4-arg form is deprecated and never called.
- **`@Shadow` does not resolve an INHERITED field** — use `@Accessor` on the declaring class.
- **Extension methods are invisible to an import grep** (`Entity#getPersistentData` is one). Compile into
  `:common` to find loader coupling.
- **Never implement a vanilla INTERFACE from `:common`** — Fabric's API adds methods to some. Use a
  `java.lang.reflect.Proxy` (see `SpinningPeppermintRenderer.auraCollector` and `ItemWidget`).
- **A new `:common` client mixin must be listed in BOTH** the common client config (bare name) and the neoforge
  config (`client.`-prefixed). NeoForge does not load the common config.
- **Audit markers before believing them** — but note last session inverted this twice: `ACRarityEnumParams` claimed
  an API was gone when it was still there, and `SpinningPeppermintRenderer` claimed a hook did not exist when it did.
