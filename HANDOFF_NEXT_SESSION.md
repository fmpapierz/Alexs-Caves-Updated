# Next session

Updated 2026-08-17. Branch `phase-g-fabric-port`, HEAD `1a61bcf7` **plus uncommitted work** (see below).
All three modules compile green under `--rerun-tasks`. `:fabric:runServer` reaches `Done (0.265s)!` with zero
mixin failures. Both `:neoforge:runClient` and `:fabric:runClient` boot to the main menu with zero missing
textures and zero mixin failures.

---

## ⚠️ STATE: the four remaining features are APPLIED but NOT YET COMMITTED and NOT YET CONFIRMED BY EYE

The previous handoff's four outstanding features — the Watcher "bubble", item magnetism, the JEI nuclear furnace
category, and the Fabric rarity colours — **are all applied in the working tree.** They are boot-clean on both
loaders but **nothing has been verified in game**.

**The in-game checklist is `TEST_LIST_FOUR_FEATURES.md`.** Work it before committing; it states, for every step,
what working looks like and what broken looks like, and it flags three tests that would otherwise pass
meaninglessly.

If the tests pass, commit. If a test fails, the per-feature detail is in `RENDER_BACKLOG.md` items 4–6.

### START PROMPT if the tests already passed

> Continue the Alex's Caves 26.2 port on branch `phase-g-fabric-port`. The four features from the last handoff
> (Watcher bubble / item magnetism / JEI nuclear furnace / Fabric rarity colours) are applied and I have now
> tested them — here is what passed and what did not: [...]. Read `TEST_LIST_FOUR_FEATURES.md`, `RENDER_BACKLOG.md`
> and the memories `mc-262-api-drift-gotchas` (mixin section AND the new post-chain section) and
> `alexs-caves-262-port`.

---

## What is genuinely left

`RENDER_BACKLOG.md` is the ordered list. The short version:

1. **Tremorsaurus culling box** — `AtlatitanRenderer` is the worked example.
2. **Underground-cabin icon on a vanilla filled map** — needs a `map_decoration_type` JSON + atlas sprite.
3. **`ItemFrameRendererMixin`** — the one remaining parked mixin.
4. **Two NEW loader gaps, both the same shape** (found this session, deliberately out of scope then):
   - **Backlog 9 — the magnet eye-height hook.** `CommonEvents.resizeEntity` is a NeoForge `EntityEvent.Size`
     handler, and that event exists *only* because NeoForge patches `Entity#refreshDimensions` to fire it. Vanilla
     has no hook, so Fabric never gets one and a magnet-attached entity's eye height is wrong there.
     `EntityMagnetismMixin.ac_getEyePositionLerp` deliberately does not cancel for `Direction.UP` **because it
     assumes that hook exists** — so the two must be fixed together. Fix: `:common` `@Inject` at the TAIL of
     `refreshDimensions()V` + `@Shadow` on the private `eyeHeight`, then delete the NeoForge handler.
   - **Backlog 10 — `WatcherPossessionAccessor` is implemented only by the `:neoforge` `LivingEntityMixin`**, so
     `FabricCommonEvents.java:201`'s `instanceof` is always false and the possession damage-immunity silently does
     nothing on Fabric. Same fix shape as above; `EntityMagnetismMixin` is the worked example for moving a duck.
5. **`submarine_light.json` and `sugar_rush.json`** are still pre-26.2 post chains.
   **`assets/alexscaves/post_effect/watcher_perspective.json` is now the worked example for porting them** — and
   the format facts are all recorded in `mc-262-api-drift-gotchas`. (`sepia.json` in the same folder is *dead*,
   not unported: the book GUI's sepia pass became a render type.)
6. **`ACArmorRenderProperties` (`:neoforge`) is wholly dead** — registered with no `RegisterClientExtensionsEvent`,
   and its two NOTE markers about `HumanoidArmorLayerMixin` are stale. Delete it or register it.
7. Twelve `TODO(26.2-runtime)` markers — a separate backlog that has never been touched.

## Build and run

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava --rerun-tasks
./gradlew :neoforge:runClient      # run dir neoforge/run   (JEI is runtimeOnly here, so JEI tests work)
./gradlew :fabric:runClient        # run dir fabric/runs/client
./gradlew :fabric:runServer        # the cheap mixin-batch proof: "Done (0.3s)!" + 0 mixin failures
```
Both clients can run concurrently from separate Gradle invocations — verified this session.
Never `gradlew --stop` (machine rule: it kills other projects' running games); kill a stuck dev client by PID
after matching its command line to this project's path.

## Standing cautions — all paid for in this port

- **`require = 1` on every injection.** The NeoForge config sets `injectors.defaultRequire: 0`, which turns a
  wrong target into silence. *(An `@Accessor`/`@Invoker` is exempt — Mixin throws at apply time regardless.)*
- **A mixin compiling proves nothing.** Only a boot proves it applies.
- **A broken POST CHAIN does not fail silently either — it crashes or kicks you to the title screen** and can
  rewrite `options.txt`. Back that file up before first-booting a new chain.
- **For anything `:neoforge`, read `minecraft-patched-<ver>-sources.jar`, not the vanilla jar.**
- **When a method's ACCESS differs between the two jars but the state it writes does not, use `@Accessor` on the
  fields rather than `@Invoker` on the method.** That is how `GameRenderer#setPostEffect` was solved.
- **`@Shadow` does not resolve an INHERITED field** — use `@Accessor` on the declaring class.
- **Extension methods are invisible to an import grep.** Compile into `:common` to find loader coupling.
- **Never implement a vanilla INTERFACE from `:common`** — use a `java.lang.reflect.Proxy`.
- **A new `:common` mixin must be listed in BOTH** the common config (bare name) and the neoforge config
  (`client.`-prefixed for client mixins). NeoForge does not load the common config.
- **Parallel agents in one working tree work well if their file sets are disjoint and none of them runs Gradle** —
  four features landed cleanly this way. The adversarial verify pass afterwards is what caught the real defects,
  and none of them were in the code the appliers had written.
- **Audit markers before believing them**, in both directions.
