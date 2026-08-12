# Handoff — render stand-ins and two block interaction bugs

Updated 2026-08-11 (second session). Branch `phase-g-fabric-port`, HEAD `f1362c6f`.

The working tree is **clean**. The 27 uncommitted files this document used to warn about are committed, as the
six separate changes it specified (`9cd66c58`..`9aac41ce`).

## What happened to the three tasks

### 1. Siren light dye — FIXED (`d3e0afbd`)

**The lead in the previous version of this doc was wrong**, and wrong in a way worth recording: it sent the
reader toward `DyeItem#getDyeColor()`, which **does not exist in 26.2**.

`DataComponents.DYE` is exactly right. Every vanilla dye is registered `.component(DataComponents.DYE, colour)`
(`Items#DYE`), and it is what `DyeItem`'s own sheep and sign paths read.

The actual break was one line down. 26.2's `DyeColor` constructor runs its text colour through `ARGB.opaque`, so
`getTextColor()` returns `0xFF______` where pre-26.2 it returned bare RGB. `SirenLightBlockEntity` stores RGB and
uses **negative** as its "never dyed" sentinel, so every dye colour read straight back out as undyed. White is
worse: `0xFFFFFFFF` **is** `-1`, so it also equalled the initial value and `setColor` returned false, refusing the
interaction outright. Fixed by masking the alpha off in `setColor`, which owns that sentinel.

Two more from the same sweep, both fixed in the same commit:
- the siren light **item**'s green lens layer drew fully transparent — `ARGB.colorFromFloat` is **alpha-first**
  and the pre-26.2 `renderToBuffer` was alpha-last, so the four floats were transcribed straight across;
- `ConfectionOvenBlockEntity`'s gingerbread team colour took `getTextColor` in one branch and a bare RGB random
  in the other. Latent only — its renderer (`GingerbreadManRenderer.TeamOverlayLayer`) is still a stub.

### 2. Abyssal altar — INVESTIGATED, almost certainly not a regression

No code change. Three independent checks say the item-model origin convention did **not** move in 26.2:

- `ItemTransform.apply` still does the `-0.5, -0.5, -0.5` centring, on both of its branches;
- `block/block`'s `fixed` display transform is still `scale 0.5`;
- vanilla's own `CampfireRenderer` uses constants **byte-identical** to 1.20.1 (`0.44921875`, `-0.3125`, `0.375`)
  for the same FIXED-context item-on-a-block problem.

Working the transform chain through: a block item ends up a 0.25-block cube centred at y = 1.02, i.e. spanning
**y 0.895 to 1.145**. The altar's top slab is `from [0,12,0] to [16,16,16]`, so its top face is at y = 1.0 —
leaving about **42% of the cube below the surface**. 1.20.1 computes the same numbers. Flat items look right
because `item/generated`'s `fixed` transform is scale 1 and the sprite is a 1-pixel slab centred on the origin.

**Still to do:** confirm by eye against that 42% prediction. If it looks materially deeper, the reasoning above is
wrong somewhere and it is worth re-opening.

### 3. Shader stand-ins — ALL 22 PORTED (`9769c7b1`, `409a859a`, `f1362c6f`)

`ACRenderTypes` has **no stand-ins left**. Scope was agreed with the user as all 22, not just the observed
defects.

Reference for every port is the **1.21.1** source recovered from git (`a4415fd1`), not the 1.20.1 worktree — this
port descends from the 1.21.1 branch and several types differ between them.

**The recurring defect was blending.** Six AC types set TRANSLUCENT on vanilla's energy-swirl shader and all six
fell back to the stock `RenderTypes.energySwirl`, which is additive — that is why the tesla bulb orb, the
crucible's liquid and hexagons, the rainbow and the void-being cloud all read washed out. Conversely `eye_alpha`,
`nucleeper_lights` and `ambersol_shine` were additive and got translucent stand-ins. The crucible beam's "cuts out
abruptly at low pulse" was the same coin: under an additive blend a low alpha can no longer brighten anything, so
it did not fade, it stopped being visible in one step.

Ten needed only pipeline state. Six needed AC's own GLSL — and most of those turned out to be vanilla's
`core/entity` mega-shader with a vertex wobble, so gel and bubbled ship a **vertex stage only** and pair it with
vanilla's `core/entity.fsh`.

`ACPostTarget` generalises `ACHologramTarget` for the two effects whose look is the **blur** of a silhouette
rather than the silhouette (radiation glow, purple witch halo). 26.2's post system cannot express "blur a buffer a
mod owns and add it back", so the chain runs by hand.

Two deliberate approximations, both documented at the source:
- the purple witch chain drops its opening `entity_outline` pass, so the halo is a blurred **solid** rather than a
  blurred outline;
- the blur is a box rather than a gaussian.

The 21 dead pre-26.2 `shaders/core/rendertype_*.{json,vsh,fsh}` files were deleted (`f1362c6f`, its own commit).
26.2 cannot load any of them and two sessions have now had to be told not to trust that directory.

## Verification state

`:neoforge:runClient` boots and reaches a world. **All 21 AC pipelines compile clean** — no errors and no
`GlProgram` unused-sampler warnings for `alexscaves` (the only two in the log are NeoForge's own). Ten minutes of
live play produced no render errors, exceptions, or GL errors.

That proves the GLSL is valid and the bind groups are right. It does **not** prove anything looks correct.

### What still needs eyes

**Highest risk first:**

1. **The nuclear furnace glow, and everything else on `getEyesAlphaEnabled`.** It now uses an `EQUAL` depth test,
   which is what pins a glow decal to the surface it belongs to (vanilla uses the same idiom for armour decals).
   If the base and glow passes do not produce bit-identical depth, the glow **vanishes entirely** rather than
   looking slightly off — and this type feeds ~15 call sites (raygun, galena gauntlet, resistor shield, submarine
   buttons, a dozen mob glow layers), so a failure is global and obvious. One-line fix if so.
2. Siren light + dye, **including white specifically** (the case that failed hardest).
3. Abyssal altar against the 42% prediction above.
4. The blend fixes: tesla bulb orb, siren light cones, crucible liquid/hexes/ghost item, and the beam shell
   fading rather than cutting out.
5. Live GLSL paths: Licowitch possession (purple witch), water bolt (bubbled), cave book (sepia).
6. **Fabric**, for the submarine — its first-person hook is a NeoForge event on one side and a mixin on the other,
   so it is genuinely two code paths. Not yet run this session.

**Built but untravelled**, because their renderers are still `TODO(26.2-render)` stubs — the types are correct but
nothing draws with them yet: `getRadiationGlow` / `getBlueRadiationGlow` (`ACPotionEffectLayer`, `RaycatRenderer`),
`getRaygunRay` (`RaygunRenderHelper`), `getTremorzillaBeam` (`TremorzillaRenderer#renderBeam`, still inside a
block comment), `getGel` / `getGelTriangles` (`FerrouslimeRenderer`).

Ten of the twelve block entity renderers ported in `5bb4b375` are also still unverified — only the nuclear furnace
and hologram projector have been seen working. The systemic checks for those are unchanged:

1. **Two of the same block in one view at different states** (two gobthumpers out of phase, two siren lights dyed
   differently, two crucibles at different fills). If they snap to one identical state, the shared-static-model
   deferred-pose bug is back.
2. **Partial-model culling** — turn until a block with a large effect is just off screen while the effect is still
   visible. Nothing may blink out.
3. **Smooth not stepped** — animation must interpolate between ticks, not jump 20 times a second.

## Building and running

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava
./gradlew :neoforge:runClient      # or :fabric:runClient
```

A green incremental `:common:compileJava` can hide errors in unchanged files — the loader compiles are the real
gate, and `--rerun-tasks` is the honest one.

## Notes for whoever is next

- `mc-262-api-drift-gotchas` gained a whole **custom shaders** section this session. Read it before touching
  `ACInternalShaders`; the reversed-Z and additive-vs-translucent traps are the ones that cost time.
- **The decompiled reference at `ModDev/neoforge262-ref` lies about access modifiers.** `RenderPipelines`'
  pipeline snippets render as `public` there and are `private` on the real classpath. Verify by compiling.
- `RenderPipeline#toBuilder()` is a NeoForge patch — unusable from `:common`.
- `fabric/runs/` has 14 tracked files (logs, `server.properties`, `options.txt`) that show up modified after every
  run and are pure noise. Worth a `git rm --cached` plus a `.gitignore` entry, but it was left alone as
  out of scope.
