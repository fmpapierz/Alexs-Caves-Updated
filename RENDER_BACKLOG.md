# Render backlog — closed

Updated 2026-08-13. Branch `phase-g-fabric-port`.
(`REMAINING_WORK.md` is the older Phase F spec and is stale. `TEST_LIST.md` is the in-game checklist.)

**There are no `TODO(26.2-render)` markers left.** The count went 325 → 15 → 0 across the last two sessions.
What remains is recorded as `NOTE(26.2-render)` at the point in the code it affects; `grep -rn "NOTE(26.2-render)"`
is the authoritative list and each one states its own reason.

## What closed last, and how

| Was | Outcome |
|---|---|
| `PostEffectRegistry` (6 markers) | **Deleted.** `ACPostTarget` + `ACHologramTarget` had already superseded it: each effect owns a private target and the `OutputTarget` on the matching `ACRenderTypes` entry arms the composite when geometry is actually drawn, so `renderEffectForNextTick` had nothing left to do. The three `post_effect` JSONs went with it |
| Submarine first-person cabin composite | **Done.** `GameRenderer.handAndScreenSubmitNodeStorage` is the submit hook the port was told did not exist — `renderItemInHand` and `ScreenEffectRenderer` both use it and `renderLevel` flushes it. Hook moved from before `renderItemInHand` to after it, which is also after the depth clear |
| Luxtructosaurus sky darkening | **Done.** A `SKY_COLOR` environment-attribute layer. The old note said the blend was blocked on `acSkyOverrideColor` having no writer; the per-BIOME colour turned out to be obsolete (vanilla blends it), and the boss darkening — the part that really was missing — needs no such field |
| Polarity armour trim invisible | **Done.** The mixin that injected it into vanilla's atlas could never apply in 26.2 (`SpriteResourceLoader` became an interface). Replaced with `assets/alexscaves/atlases/armor_trims.json`, and the textures moved to 26.2's `trims/entity/humanoid[_leggings]/` roots |
| MagLev minecart still noisy | **Done.** `MinecartSoundInstanceMixin` was written but registered in no config, so only the *ridden* variant was being muted |
| Jelly bean eat particle colourless | **Done.** `ItemColors` is gone and unreadable from a particle, but the lookup was never generic — two items emit it and both colour functions are in `:common` |
| `SubmarineSound`, `ChunkCache#getShade`, `ACRenderTypes`, `ConfectionOvenBlockEntity`, `ClientLevelMixin` | Stale or non-gaps. See commit `08b8bf95` |
| `AdvancedPathNavigate` path debug | Genuinely dropped, with the 26.2 replacement mechanism recorded |
| The four dynamic item tints | **Done.** `ACItemTintSources` in `:common` — four `ItemTintSource` codecs registered under AC ids on both loaders (NeoForge event; Fabric writes to the access-widened `ItemTintSources.ID_MAPPER`), plus a `tints` array in each of the five `items/*.json`. Every value forced opaque, because a tint multiplies alpha too |
| The frosting block tint on Fabric | **Done.** The tint moved to `ACBlockTintSources` in `:common` and Fabric registers it through fabric-rendering-v1's `BlockColorRegistry`, which is the exact shape of NeoForge's event (`List<BlockTintSource>`, `Block...`) and queues anything registered before `BlockColors.createDefault`. No data half exists for block tints; the models' `"tintindex": 0` was already there |

## What is left — all `NOTE(26.2-render)`, none of it blocking

Ordered by how much a player would notice:

1. **Tremorsaurus culling box** — `Entity#getBoundingBoxForCulling` moved to the renderer; `TremorsaurusRenderer`
   has not taken the new hook, so it pops out at the screen edge. `AtlatitanRenderer` is the worked example.
2. **Underground-cabin icon on a vanilla filled map** — needs a `map_decoration_type` JSON and an atlas sprite.
3. **Spinning peppermint's purple-witch aura** — `ItemStackRenderState#submit` offers no hook to redraw an item
   with one of our render types.
4. **The Watcher possession overlay — DEFERRED POLISH, and the highest-value item left.** Reported in game as
   "a third-person view that moves around wildly while my body stays still". **The camera is not broken.** The
   whole possession chain was audited against the 1.21.1 original and is faithfully ported: entity event 77 →
   `ClientProxy.setRenderViewEntity` → `Minecraft.setCameraEntity` reparents the camera onto the Watcher and pins
   first person, the frozen body is `WatcherEntity` deliberately zeroing the player's movement inputs, and your own
   model is not drawn while the camera is parented elsewhere — the same rule in both versions. Riding the Watcher's
   eyes is the design.
   What is missing is the pair of **masks** that covered it: (a) the `WATCHER_EFFECT` fullscreen blit that
   `ClientProxy.preScreenRender` used to draw, which was **fully opaque at both ends of the possession** because
   possession strength is forced to 1.0 at the start and driven back to 1.0 as you mash to escape — so the swoop
   was never visible unmasked; and (b) the `alexscaves:shaders/post/watcher` post effect covering the middle,
   whose chain JSON is still pre-26.2 and whose `GameRenderer#loadEffect` is gone.
   **The overlay alone removes the reported symptom** and is a contained job: an `ACHudHandler.drawWatcherPossession`
   mirroring `drawNukeFlash`, wired from the two hooks that already feed it (NeoForge `RenderGuiEvent.Post`, Fabric
   `HudNukeFlashMixin`). Full detail and the exact patch are in the `NOTE(26.2-render)` on
   `ClientProxy.preScreenRender`.
5. **AC's four custom rarity name colours on FABRIC.** Fixed on NeoForge (its `Rarity` still takes a
   `UnaryOperator<Style>`, so sweet is its real `0xFF8ACD` pink and rainbow animates again). Vanilla's `Rarity`
   carries only a `ChatFormatting` with no arbitrary-RGB slot, and Fabric has no enum extension, so
   `ACItemRegistry.safeRarity` collapses all four to `EPIC` there. Giving Fabric the real colours means mirroring
   NeoForge's patch with mixins at the three places vanilla tints an item name — `ItemStack#getStyledHoverName`,
   `ItemStack#getDisplayName`, `Hud#extractSelectedItemName` — reading `ACRarityStyles` and selecting by item tag
   (`demonic_rarity` / `nuclear_rarity` / `sweet_rarity` / `rainbow_rarity`), which keeps the ~15
   `.rarity(getRarityX())` call sites untouched and makes it datapack-overridable. Animation works on both
   loaders: the style operator is re-applied per frame.
6. **Item magnetisation is rough** — reported in game as "sometimes ingots attract, works best with one, worse
   with several; also attracts the player when holding an ingot". The magnet block drives attraction from its own
   tick in `:common`, which is why it works at all on Fabric, but `ItemEntityMixin` (the per-item-entity half) is
   `:neoforge`-only. Parked for a polish pass with the Watcher overlay at the user's request.
7. **Magnet head rotation from a render event**, the GUI z-level notes, `BlockColorFinder`'s averaging
   approximation, and the book widgets' lost `Lighting.setupForFlatItems`.
8. **`ItemFrameRendererMixin`** — the one remaining parked mixin (cave map in an item frame).

## ⭐ FOUR PATCHES ALREADY AUTHORED AND VERIFIED — apply these first next session

All four were researched against the vanilla AND NeoForge-patched sources, came back `feasible: yes` at high
confidence, and are saved in full. **Read them before re-investigating anything below.**

```
(local tooling log)
```
One JSON object per line; the `patch` field of each `{"type":"result"}` entry holds the exact edits.

1. **Item magnetism** — the big one, and the reason it was not applied: it moves the whole magnetic core out of
   the `:neoforge` `EntityMixin` into a new `:common` `EntityMagnetismMixin` on **`Entity#tick`**, the hottest
   path in the game, with `@Shadow` on private vanilla fields (`position`, `dimensions`). It also deletes
   `ItemEntityMixin` (its work is covered because `ItemEntity.tick()` calls `super.tick()` — keeping both would
   apply magnetism twice a tick). Wants a fresh session and a boot test, not a tired one.
   Diagnosis worth keeping: **Fabric has no magnetic entity layer at all** — `tickMagnetism` has no caller there,
   nothing implements the duck, so every read is `Vec3.ZERO`. The only live force is `MagnetBlockEntity.pushEntity`,
   a flat unaccumulated `0.2`/tick impulse inside a one-block beam. That is exactly why ingots "sometimes"
   attract and why several behave worse than one: without the per-entity accumulator (blend ×0.9, decay to 8%)
   every source sums linearly instead of converging.
2. **JEI Nuclear Furnace** — rewire to 26.2's network-synced `RecipeMap`. The category is dropped entirely today
   because `registerRecipes` registers an empty list.
3. **Spinning peppermint aura** — feasible after all, via a `submitItem`-intercepting collector proxy, the same
   pattern `ItemWidget` already uses. The `NOTE(26.2-render)` claiming no hook exists is wrong.
4. **Fabric rarity colours** — item tags plus three name-styling mixins, with the complete item lists worked out.

## Not render, and still open

Twelve `TODO(26.2)` / `TODO(26.2-runtime)` markers, a separate backlog from this one:
`AbstractMinecartMixin` (4 — maglev interpolation and render offset, `getPos(DDD)` removed), `FlowingFluidMixin`
(`canHoldFluid` went private static), `FoodDataMixin` (primordial armour raw-meat bonus), `IllagerMixin`
(`isAlliedTo` is final now), `LocalPlayerMixin` (FluidType eye check), `ACRarityEnumParams` (3 — custom and
animated item-name colours), `MagneticWeaponRenderer` (deferred lightning bolt).

## The three "AI regressions" — not regressions

Diffed against `git show 9cf97b2f:` originals; every difference is a correct 26.2 API migration and the goal
lists are identical. The tests were wrong, not the code — see `TEST_LIST.md` §8. In short: a **creative player
can never be targeted by anything**; the tremorsaurus has never attacked villagers; a gummy bear only picks up a
Sweetish Fish of its own colour; and the Forsaken's real fix (`getStepHeight` was a NeoForge patch binding to
nothing, so it was pinned at 0.6 step height and leapt instead of closing to melee) was already in the tree.

## Confirmed NOT bugs — do not re-investigate

| Report | Reality |
|---|---|
| Abyssal chasm is full of water | **Correct — it is a flooded deep-ocean trench by design.** Its spawn lists are `water_ambient` (lanternfish, tripodfish, sea pig, gossamer worm), `water_creature` (squid, dolphin) and `underground_water_creature` (glow squid, **hullbreaker** — a boss that hunts boats and submarines), it ships `water_fog_color` / `water_color`, and its structures are `ocean_trench` and `abyssal_ruins`. Reported on both loaders, which was itself the hint it was not a parity bug |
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
| Darkness Incarnate "does nothing / despawns instantly" | `DarknessArmorItem` only grants it when `!isInLight(entity, 11)`. In daylight it is refused; **confirmed working at midnight**. The flight it grants is also the design |
| Cave book invisible in a large window | The picture-in-picture base transform scales DEPTH by the GUI scale, so the book was clipped by the far plane. Fixed |
| Tremorsaurus will not attack a villager | It never did. Not in its target list, in either version |
| Gummy bear will not attack a pig | A pig is not in its target list either |
| No AC mob attacks me | You are in creative. An invulnerable player fails `canBeSeenAsEnemy` |
