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
4. **Watcher possession fullscreen overlay**, **magnet head rotation from a render event**, the GUI z-level notes,
   `BlockColorFinder`'s averaging approximation, and the book widgets' lost `Lighting.setupForFlatItems`.
5. **`ItemFrameRendererMixin`** — the one remaining parked mixin (cave map in an item frame).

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
