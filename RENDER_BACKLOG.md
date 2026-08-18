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
4. ~~**The Watcher possession overlay.**~~ Done, in two halves. The `WATCHER_EFFECT` fullscreen red blit landed
   last session as `ACHudHandler.drawWatcherPossession`. The other half — the **"bubble"**, i.e. the
   `alexscaves:watcher_perspective` post chain — landed this session: the chain is now at
   `assets/alexscaves/post_effect/watcher_perspective.json` in 26.2 format (two `minecraft:post/box_blur` passes
   standing in for the two `citadel:blur` ones, AC's own `alexscaves:post/watcher_blur` compositing them, and a
   `minecraft:post/blit` carrying the original `ColorModulate [1.0, 0.6, 0.4, 1.0]`), and it is driven from
   `:common` by `ACWatcherPostEffect`, ticked by `ACClientTickHandler` on both loaders.
   Facts worth keeping: **`minecraft:post/box_blur` and `minecraft:post/blit` ARE usable from a mod's chain JSON**
   — the memory note that box_blur is unusable applies only to driving a blur by hand from Java (`ACPostTarget`),
   because from a chain JSON `PostChain` fills the `BlurConfig`/`BlitConfig`/`SamplerInfo` UBOs itself. A
   mod-declared UBO also works (vanilla's own `spiderclip.fsh` does it), but its value is baked once from the JSON
   in the `PostPass` constructor and can never be updated from Java. Target names must be legal `Identifier` paths,
   so the old chain's `largeBlur` would not have parsed. `GameRenderer#setPostEffect` is private in vanilla and
   public in the patched jar, so it is reached with two `@Accessor`s on the private `postEffectId`/`effectActive`
   fields instead of an `@Invoker` — same on both loaders.
5. ~~**AC's four custom rarity name colours on FABRIC.**~~ Done. Fabric restyles the name at the three places
   vanilla tints one — `ItemStack#getStyledHoverName` and `ItemStack#getDisplayName` (`ItemStackRarityNameMixin`)
   and `Hud#extractSelectedItemName` (`client.HudSelectedItemNameMixin`) — selecting the `ACRarityStyles` operator
   by item tag (`alexscaves:demonic_rarity` / `nuclear_rarity` / `sweet_rarity` / `rainbow_rarity`), so the ~15
   `.rarity(getRarityX())` call sites stayed untouched and the mapping is datapack-overridable. The mixins are
   **Fabric-only on purpose**: NeoForge's extended `Rarity` is already the source of truth there, and a second
   tag-driven one would let a pack recolour a name on one loader but not the other. Rainbow animates on both.
   Known divergence, recorded on `ACRarityStyles.byTag`: on Fabric the tag outranks an explicitly overridden
   `minecraft:rarity` component, where on NeoForge the component wins.
6. ~~**Item magnetisation is rough.**~~ Done. The diagnosis was that **Fabric had no magnetic entity layer at
   all** — `MagnetUtil.tickMagnetism` had no caller and nothing implemented `MagneticEntityAccessor`, so every
   read was `Vec3.ZERO` and the only live force was `MagnetBlockEntity.pushEntity`, a flat unaccumulated
   `0.2`/tick impulse inside a one-block beam. That is why ingots only "sometimes" attracted and why several
   behaved worse than one: without the per-entity accumulator (blend ×0.9, decay to 8%) every source summed
   linearly. The magnetic half of the `:neoforge` `EntityMixin` is now the `:common` `EntityMagnetismMixin` on
   `Entity#tick`, and `ItemEntityMixin` was **deleted** — `ItemEntity.tick()` calls `super.tick()` in both jars,
   so keeping it applied magnetism twice a tick on NeoForge. Being pulled while *holding* an iron ingot is
   upstream behaviour, not a bug. **Still divergent:** the eye-height half of the walk-on-magnets feature is a
   NeoForge-only `EntityEvent.Size` handler (`CommonEvents.resizeEntity`) with no `:common` equivalent, so a
   magnet-attached entity's eye height is wrong on Fabric — see the leftovers list below.
7. **Magnet head rotation from a render event**, the GUI z-level notes, `BlockColorFinder`'s averaging
   approximation, and the book widgets' lost `Lighting.setupForFlatItems`.
8. **`ItemFrameRendererMixin`** — the one remaining parked mixin (cave map in an item frame).
9. **The magnet eye-height hook is still NeoForge-only** (new, found while porting item 6). `CommonEvents.resizeEntity`
   is an `EntityEvent.Size` handler, and that event exists only because NeoForge *patches* `Entity#refreshDimensions`
   to fire it — vanilla's has no hook, so `:common`/Fabric never gets it. Consequence: on Fabric a ceiling-attached
   entity's interpolated eye position and every `getEyeY()` reader keep the standing value.
   `EntityMagnetismMixin.ac_getEyePositionLerp` deliberately does not cancel for `Direction.UP` *because* it assumes
   that hook exists. Fix is a `:common` `@Inject` at the TAIL of `refreshDimensions()V` with a `@Shadow` on the
   private `eyeHeight` field, then delete the NeoForge handler so both loaders run one path.
10. **`WatcherPossessionAccessor` is implemented only by the `:neoforge` `LivingEntityMixin`**, so
    `FabricCommonEvents.java:201`'s `instanceof` is always false and the possession damage-immunity silently does
    nothing on Fabric. Same shape of fix as item 9.

## ⭐ THE FOUR AUTHORED PATCHES ARE ALL APPLIED — this section is history, not a to-do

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
