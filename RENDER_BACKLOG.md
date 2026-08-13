# Remaining render work — ordered

Written 2026-08-12, after the first two play tests. Branch `phase-g-fabric-port`.
(`REMAINING_WORK.md` is the older Phase F spec and is now stale — both loaders boot and the multiloader split
is done. This file supersedes it for render work.)

`TEST_LIST.md` is the in-game checklist and is still only partly worked through. This file is the *code*
backlog, in the order it should be done.

## Step 0 (IN FLIGHT) — read the diagnostics

`client/render/ACRenderDebug.java` is TEMPORARY. It logs the first 5 occurrences of each key and then every
200th, so a per-frame path does not flood the log. Grep a run for `AC-RENDER-DEBUG`.

| Key | Answers |
|---|---|
| `book/submitState` | Does the screen submit a PiP state at all, and with what `bookScale` / `openGui` / entry |
| `book/renderToTexture` | Is the PiP renderer registered and actually invoked — the make-or-break one |
| `book/modelDraw` | Does the DEFERRED book geometry lambda run, i.e. does the submit survive to draw |
| `book/pageType0..3` | Are the four page transforms reached |
| `book/renderPage` | Does PageRenderer run, and does it have an entry, text lines and widgets |
| `potionLayer/submit` | Does ACPotionEffectLayer attach and run, on which entity, with which effects + config flag |
| `potionLayer/darkness` | Does the darkness branch run, and what intensity does it compute |

How to read them:

- `submitState` yes, `renderToTexture` no → the PiP renderer is not in `GuiRenderer`'s pool. A registration
  problem, not a drawing problem.
- `renderToTexture` yes, `modelDraw` no → the submitted geometry is dropped inside the PiP pass (render type or
  feature dispatcher).
- Both yes, nothing visible → a transform problem. Prime suspect: the base transform's **negative Z scale**
  (`poseStack.scale(s, s, -s)` in `PictureInPictureRenderer.prepare`). The 1.21.1 transform chain was written
  for GUI handedness, so the book may be drawing inside-out or off the near plane. First thing to try is a
  compensating `scale(1, 1, -1)` at the top of `CaveBookScreen.renderBook`.
- `renderPage` reporting `entry=NULL` or `lines=0` → the page DATA is not reaching the renderer and the fault is
  upstream of rendering entirely.
- `potionLayer/submit` never appearing → `LivingEntityRendererPotionLayerMixin` is not attaching the layer, and
  ALL four effects are dead, not just darkness.

**Delete `ACRenderDebug` and its call sites once both are settled.**

## Step 1 — the cave book, to "perfect"

1. Fix whatever step 0 identifies.
2. Then the five page widgets in `client/gui/book/widget/` (10 markers): `ImageWidget`, `ItemWidget`,
   `EntityWidget`, `EntityBoxWidget`, `CraftingRecipeWidget`. Everything they need now exists: a real
   `SubmitNodeCollector` on the page, `ACRenderTypes.getBookWidget(texture, sepia)`, `submitText`,
   `ACNestedEntityRenderer` for entities, `ItemStackRenderState` for items, `level.recipeAccess()` for recipes.
   `EntityWidget` also needs the 26.2 ValueInput API to build its display entity from NBT — see how
   `client/render/blockentity/HologramProjectorBlockRenderer` already loads one.
3. Restoring the widgets is what finally makes the `sepia` branches in ~10 entity renderers reachable; they are
   ported but nothing has ever exercised them.

## Step 2 — the tractable gaps

These three were written off too early. Each has a real 26.2 route.

- **Nuclear bomb / thrown waste drum heat tint.** `submitMovingBlock` takes no tint, but
  `submitBlockModel(poseStack, renderType, List<BlockStateModelPart>, int[] tintLayers, light, overlay, outline)`
  does. Resolve the block's model parts and pass the heat colour as a tint layer.
- **Gummy bear held item.** Reuse the relaxed-bound layer the Deep Ones got
  (`DeepOneRenderer.DeepOneItemInHandLayer`). Promote it to a shared `client/render/ACItemInHandLayer` while
  doing so: `GingerbreadManRenderer` and `LicowitchRenderer` each carry their own copy of the same shape, and
  `SeaPigRenderer` wants one.
- **Spinning peppermint hurt flash.** The second full-red pass is expressible as overlay coords —
  `OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(hurt))` on the existing draw.

## Step 3 — the two first-person passes

Both were called blocked on "a screen-space hook 26.2 does not offer". Re-test that: a **GUI layer** should
serve for a fullscreen overlay, and AC already has HUD draw paths on both loaders (`HudNukeFlashMixin` on
Fabric). If a GUI layer works for the bubble, the submarine cabin may follow the same route.

- Bubbled first-person overlay — `ACPotionEffectLayer.renderBubbledFirstPerson`.
- Submarine first-person second pass — `SubmarineRenderer.renderSubFirstPerson`. The submarine already renders
  in first person through the ordinary entity pass; what is missing is only compositing the cabin on top.

## Step 4 — the parked client mixins (18 markers in `mixin/client`)

A session of their own: `CameraMixin` (mag camera / shake), `GameRendererMixin`, `LevelRendererMixin` (sky,
mostly obsolete), `ItemFrameRendererMixin` (cave map in a frame), `ClientLevelMixin` (obsolete, likely
deletable).

## Not render — but blocking render testing

Confirmed in play as AI/goal behaviour, not drawing:

- Tremorsaurus does not attack villagers → the held-mob-in-jaw layer cannot be exercised.
- Forsaken attacks but never picks mobs up → its held-mob layer cannot be exercised.
- Gummy bear does not attack or hold.

The Relicheirus DOES eat a Trilocaris and that layer is confirmed working — good evidence the nested-entity
render path is sound and these three are server-side goal regressions from the Phase C AI migration. Own pass.

## Confirmed NOT bugs — do not re-investigate

| Report | Reality |
|---|---|
| Dinosaur alt skins always default | Applied with an **Amber Curiosity** (retro) or **Tectonic Shard** (tectonic); never random |
| Deep One Knight noon texture | `isNoon()` is a **name** check — name it "noon" or "stinkyfish" |
| Caramel cube textures look the same | Three near-identical caramel skins; selection is correct |
| Gammaroach / Radgill / Corrodent / Brainiac static glow | Static in 1.21.1 too; only Magnetron and Boundroid animate |
| Watcher "no moths" | The moth IS the face overlay; there are no flying moths |
| Hullbreaker not pulsing | Pulse is `getInterestLevel()`-driven, zero at rest — needs a boat/submarine nearby |
| Boundroid winch despawns instantly | Self-removes without a Boundroid head; spawn the Boundroid |
| Tremorzilla / Luxtructosaurus not despawning on peaceful | Unchanged from 1.21.1; Tremorzilla is a TamableAnimal by design |
| Spawn egg on an existing mob makes a baby | Vanilla `SpawnEggItem` behaviour |
| Abyssal altar items sit partly sunk | Verified correct two sessions ago |
| Darkness Incarnate "does nothing / despawns instantly" | `DarknessArmorItem` only grants it when `!isInLight(entity, 11)`. In daylight it is refused; **confirmed working at midnight**. The flight it grants is also the design, not a mix-up |
| Cave book invisible in a large window | The picture-in-picture base transform scales DEPTH by the GUI scale, so the book was clipped by the far plane. Fixed; see `CaveBookScreen.renderBook` |
