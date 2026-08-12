# Next session — the render-stub backlog, in order

Written 2026-08-11. Branch `phase-g-fabric-port`, HEAD `b856dcba`. Working tree clean, all three modules green.

Read `HANDOFF_RENDER_STANDINS.md` for what the last two sessions did and why. This file is only the plan for what
is left, in the order it should be done.

**Do these in order. Each is independently committable and each compiles on its own — do not start the next until
the previous one builds green.**

---

## 1. The entity renderer sweep (56 files + 15 layers)

**The whole category has one root cause.** 26.2 split rendering into `extractRenderState` (has the entity) and
`submit` (has only the render state). The port stubbed everything that needed per-entity data — alt skin, is-scared,
progress values, glow alpha — because `submit` could not see the entity.

**That is already solved and in use.** `ACEntityRenderHelper.source(state, XEntity.class)` returns the source
entity off the render state (stored by `EntityRendererExtractMixin` / `LivingEntityRendererExtractMixin` via the
`ACRenderStateSource` duck). `DarkArrowRenderer` and `SirenLightBlockRenderer` are the worked examples.

### The two shapes you will hit

**(a) Texture / boolean selection from the entity** — e.g. `AtlatitanRenderer`, `BoundroidRenderer`:
```java
// TODO: pick texture from render state (was entity.getAltSkin() 0/1/2 -> TEXTURE/RETRO/TECTONIC)
```
Fix: add a field to a **custom render state subclass**, populate it in `extractRenderState`, read it in `submit`
or `getTextureLocation(state)`.

**PREFER a custom render state over `source()` where the renderer already has one.** `source()` is the escape
hatch for renderers with no state of their own; a typed field on the state is cheaper (no cast, no null check) and
is what vanilla does. Use `source()` when adding a state subclass would mean touching a base class shared with
renderers that do not need it.

**(b) A whole draw that was dropped** — e.g. `BoundroidRenderer` line 48, most of `client/render/entity/layer`:
```java
// TODO: submit pulsing glow overlay (ACRenderTypes.getEyesAlphaEnabled(getTextureLocation(state)))
```
Fix: write the submit. `ACRenderTypes.getEyesAlphaEnabled` is now a REAL port (additive + EQUAL depth) and is
confirmed working on the nuclear furnace — these layers will look right once they are drawn.

### Traps, all previously paid for

- **`submitCustomGeometry` DEFERS the draw.** With a shared `static` MODEL field, posing before submitting makes
  every instance in view draw with the last one's pose. Pass the pose as the `beforeRender` Runnable —
  `ACEntityRenderHelper.submit(..., Runnable)` exists for exactly this.
- **Citadel models draw via their own `render(...)`, not `Model#root()`.** `submitModel` compiles and draws
  nothing. Route through `submitCustomGeometry` / `ACEntityRenderHelper.submit`.
- **`ARGB.colorFromFloat(a, r, g, b)` is ALPHA-FIRST**; the pre-26.2 call was alpha-last. A literal `0F` in the
  first slot is almost always a mis-transcription and draws fully transparent.
- **`@Override` on every override.** Three separate silent bugs in this port were methods that stopped overriding
  anything.
- Colour constants need `ARGB.opaque(...)` — a bare RGB int has alpha 0 and draws invisible.

### Order within the sweep

Do the ones whose entities are easy to spawn and look at first (raycat, boundroid, gumbeeper, nucleeper,
magnetron, hullbreaker, tremorzilla), so each commit can be eyeballed. Leave the bosses for last.

Recover any original body you need from git: `git show 9cf97b2f:src/main/java/<path>` is the pre-stub 1.21.1
source, and `a4415fd1` is the last pre-port commit.

---

## 2. Baby models render adult-sized (7 files)

Real, visible, and small. Every ageable AC mob draws its baby at full adult size. Full recipe and the per-model
scale/translate constants are in `HANDOFF_RENDER_STANDINS.md` under "Baby dinosaurs render adult-sized".

The one thing to not get wrong: the baby branch sits behind `if (false)` inside the **legacy 8-arg
`renderToBuffer`**, which is dead for normal rendering. Un-gating it alone does nothing. The live path is
`BasicEntityModel#render(PoseStack, VertexConsumer, int, int, int)` and needs an override.

---

## 3. The cave book — a picture-in-picture subsystem

**Not stub-filling. Do not start it as such.** Full architecture in `HANDOFF_RENDER_STANDINS.md` under "The cave
book needs a picture-in-picture subsystem". Summary of the order:

1. Access-widen `GuiGraphicsExtractor.guiRenderState` (NeoForge AT + Fabric AW) — it is private and there is no
   vanilla helper for a modded state type.
2. `ACBookModelRenderState implements PictureInPictureRenderState`.
3. `ACBookModelRenderer extends PictureInPictureRenderer<...>`; copy `GuiBookModelRenderer`'s shape.
4. Register it — **NeoForge `RegisterPictureInPictureRenderersEvent`, Fabric a `GuiRenderer` mixin.** New
   per-loader split; model it on how `ACHologramTarget.setFactory` is wired in `NeoForgeClientProxy` /
   `AlexsCavesFabricClient`.
5. Then, and only then: `PageRenderer` text (`Font#drawInBatch`/`drawInBatch8xOutline` are gone) and the five
   widget types (image, item, entity, entity box, crafting recipe).

Restoring the book is also what unblocks the `sepia` render type, which is already ported but unreachable.

---

## Build and run

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava
./gradlew :neoforge:runClient      # or :fabric:runClient
```

A green incremental `:common:compileJava` hides errors in unchanged files. The loader compiles are the real gate;
`--rerun-tasks` is the honest one. Never `gradlew --stop` (machine rule — it kills other projects' running games).

## Read first

- Memories `mc-262-api-drift-gotchas` (the silent-failure catalogue, now with custom-shader and GUI sections) and
  `alexs-caves-262-port`.
- `HANDOFF_RENDER_STANDINS.md` — what is verified, what is built-but-unreachable, and the full marker inventory.

## Two standing cautions

- **The decompiled reference at `ModDev/neoforge262-ref` lies about access modifiers.** `RenderPipelines`' pipeline
  snippets render as `public` there and are `private` on the real classpath. Verify by compiling.
- **Audit markers before counting them as work.** 79 of 80 `client/model` markers were stale — the method they
  said was missing sat on the very next line. One `grep -L` settles it.
