# In-game test list

---

# QUICK PASS — exact commands, ~15 minutes

Everything below is new in this session and has never been seen working. Run these first; the long list after is
the full regression sweep.

**These are MINECRAFT chat commands, not shell commands — the leading `/` is part of the command.** If a line
shows up in chat as `<YourName> item replace ...` it was sent as chat and did nothing; the `/` was lost.

Setup once:

```
/gamerule doMobSpawning false
/gamerule mobGriefing false
/difficulty normal
/time set midnight
/gamemode creative
```

> **⚠️ Switch to `/gamemode survival` for anything that asks a mob to attack YOU.** A creative player is
> invulnerable, `LivingEntity#canBeSeenAsEnemy` is false for an invulnerable entity, and every targeting goal
> runs through `TargetingConditions`, so **no AC mob will ever target a creative player** — not by proximity and
> not even after you hit it. This is vanilla behaviour, not an AC bug, and it is almost certainly why the three
> "AI regressions" below looked broken. Creative is fine for everything else.

### 1. Two-of-a-kind (catches a whole class of bug at once)

```
/summon alexscaves:raycat ~2 ~ ~
/summon alexscaves:raycat ~4 ~ ~ {Age:-24000}
```
**Expect:** one adult, one HALF-SIZE baby, side by side. If BOTH are baby-sized or both adult, the shared-model
deferred-state bug is back — stop and report.

### 2. Gummy bear — held item AND held mob (two different features)

```
/summon alexscaves:gummy_bear ~3 ~ ~ {GummyColor:0}
/item replace entity @e[type=alexscaves:gummy_bear,limit=1] weapon.mainhand with minecraft:diamond_sword
```
**Expect:** the bear visibly holds a sword in its hand. That is `ACItemInHandLayer`.

For the held MOB, it has to be a **Sweetish Fish of the SAME gummy colour** — that is the only thing a gummy
bear ever picks up. Its target list is exactly `HurtByTargetGoal`, same-colour Sweetish Fish, `ProtectBabiesGoal`
and Husks, and only the Sweetish Fish branch of `GummyBearMeleeGoal` reaches `setHeldMobId`. A pig is never a
target at all. `GummyColor` is the enum ordinal: 0 red, 1 green, 2 yellow, 3 blue, 4 pink — match them.

```
/summon alexscaves:sweetish_fish ~3 ~ ~ {GummyColor:0}
```
**Expect:** the bear rears up, leaps (`ANIMATION_FISH`), and the fish appears IN its grip, drawn ONCE — if you
can see a second copy of it flopping on the ground, the double-draw suppression is broken. For the plain attack
animations (maul / swipe, no hold) use `/summon minecraft:husk` instead, or hit the bear in **survival**.

### 3. Cave book widgets (the part you saw blank)

Open the cave book and page through until you hit pages with pictures, item icons, mob previews or recipe grids.
**Expect:** all four widget types now draw, in sepia. Blank rectangles where a picture should be = still broken.

### 4. Bubbled first person (brand new, never rendered in this port)

```
/effect give @s alexscaves:bubbled 60
```
**Expect:** a bubble skin over the whole screen plus an inner sheen that drifts as you look around. Then press
**F5** — in third person you should also see the water-shell cube around your body.

### 5. Nuclear bomb heat tint

```
/summon alexscaves:nuclear_bomb ~3 ~ ~
```
**Expect:** as it arms it visibly REDDENS and brightens. Static grey = the tint is not being applied.

### 6. Magnetron (the heaviest renderer)

```
/summon alexscaves:magnetron ~5 ~ ~
```
**Expect:** a body assembled from floating blocks, with red and blue lightning arcing between its joints, and
a pulsing red/blue glow. Walk around it — the shading should respond to the angle.

### 7. Name tag + lead on a non-living entity

```
/summon alexscaves:submarine ~3 ~ ~ {CustomName:'"test"'}
```
**Expect:** the name renders above it. This is the `super.submit` fix.

### 7b. The four dynamic item tints (brand new — never rendered in this port)

```
/give @s alexscaves:gazing_pearl
/give @s alexscaves:jelly_bean
/give @s alexscaves:cave_tablet
/give @s alexscaves:biome_treat
```
**Expect:** the gazing pearl SHIMMERS through the hue wheel and the jelly bean is coloured (both animate off
wall-clock time, so they change while you watch — plain grey means the tint is not running). The cave tablet's
text layer and the biome treat's colour layer cycle a rainbow until they have a biome recorded; make one of each
carry a biome (use a tablet on a cave biome, or craft a codex at a spelunkery table) and the layer should settle
to that biome's colour. **A layer that goes fully invisible rather than white is the alpha bug** — a tint is
multiplied into the quad colour including alpha, so a non-opaque tint erases the layer.

Both loaders: the codecs are shared, but NeoForge registers them on an event and Fabric writes them straight
onto an access-widened field, so check the pearl on Fabric too.

### 7c. The frosting block tint (new on Fabric — was NeoForge-only)

```
/setblock ~2 ~ ~ alexscaves:block_of_frosting
/fill ~-8 ~ ~-8 ~8 ~ ~8 alexscaves:block_of_frosting
/fill ~-8 ~-1 ~-8 ~8 ~-1 ~8 alexscaves:block_of_frosted_chocolate
```
**Expect:** a *large* patch, not one block — the tint is a Voronoi swirl sampled from world position and most
positions are plain white, so a single block proves nothing. Over a 16×16 patch you should see faint cream/blue
swirls (the palette only goes from white down to about `#FAEBCD`, so it is subtle by design), and the pattern must
stay put when you walk away and come back. Break one for the terrain particles, which take the same tint.

**Two failure modes to tell apart:** faces going *invisible* is the alpha bug (a tint multiplies alpha, and the
helper returns bare RGB for most positions, so `ARGB.opaque` is doing real work here); flat white everywhere is
the registration not landing. Run this on **both loaders** — the tint itself is shared (`ACBlockTintSources`) but
NeoForge registers it on `RegisterColorHandlersEvent.BlockTintSources` and Fabric on fabric-rendering-v1's
`BlockColorRegistry`. Both were confirmed registered at boot; only the pixels are unseen.

### 8. Held mobs — the three that were reported as AI regressions

None of these three is a regression. The AI is a faithful port of the 1.21.1 code; what was wrong was the test.
`/gamemode survival` first.

**Tremorsaurus.** It has never targeted villagers, in 1.21.1 either — its whole target list is
`HurtByTargetGoal`, players (untamed, non-baby, within 8 blocks) and Grottoceratops / Subterranodon /
Relicheirus. The jaws close (`ANIMATION_SHAKE_PREY`) only on a target under 2 blocks in its largest dimension,
on a coin flip — or **always** on a flying target, which is the reliable way to see it:

```
/summon alexscaves:tremorsaurus ~7 ~ ~
/summon alexscaves:subterranodon ~7 ~2 ~
```
**Expect:** the tremorsaurus grabs the subterranodon and shakes it. Standing near it in survival works too, at
about one bite in two.

**Forsaken.** It picks up on 1 attack in 4, and only targets narrower than 2 blocks, so give it a moment:

```
/summon alexscaves:forsaken ~7 ~ ~
/summon minecraft:zombie ~9 ~ ~
```
**Expect:** among its slashes, bites and ground smashes, a two-handed PICKUP that lifts the zombie off the
ground. Watch it fight on **flat ground and then next to a one-block step** — the step is the actual fix under
test here (`getStepHeight` was a NeoForge patch that bound to nothing, pinning it at 0.6, so it leapt instead of
closing to melee).

**Gummy bear.** See test 2 — a same-colour Sweetish Fish.

---

Covers this session's work (entity renderers, baby models, the cave book) and everything from the previous
sessions that has never been confirmed by eye. Ordered so you can do it in one or two sittings.

Fastest setup: creative, `/gamerule doMobSpawning false`, a flat open area, and `/time set night` for anything
that glows.

---

## A. The systemic checks — do these FIRST

These three catch whole classes of regression at once. If any fails, stop and report it; the rest of the list
will be misleading.

| # | Test | What it proves | Failure looks like |
|---|---|---|---|
| A1 | Spawn **two of the same mob out of phase** — two boundroids, two gumbeepers at different charge, two nucleeper. Watch both at once. | The shared-static-model deferred-pose fix. `submitCustomGeometry` defers the draw, so posing a shared model up front makes every instance draw with the last one's pose. | Both snap to one identical pose/animation |
| A2 | Put a **name tag on any non-living AC entity** (submarine, boat, tephra) and lead one on a **lead**. | Every non-living renderer dropped `super.submit`, so name tags and leashes never drew. | No name tag above it, lead line invisible |
| A3 | Stand beside any AC mob and **walk a full circle around it**. | The normal-matrix fix — the deferred draw copied only the pose matrix, leaving an identity normal matrix, so lighting did not respond to rotation. | Shading stays fixed as you circle; the mob looks flat-lit |

---

## B. Entity renderers — new this session

### B1. Glow / overlay layers (all were drawing nothing)
Spawn each at **night** or in a dark cave. Every one should show its emissive layer.

- **Boundroid** — pulsing glow, and the glow must EXCLUDE the chains. Also: scare it (approach) → texture swaps to
  `boundroid_scared` and it shakes.
- **Boundroid winch** — glow + the dangling chain below it.
- **Gloomoth** — eyespots glow (33% alpha, subtle).
- **Lanternfish** — lantern glows.
- **Gammaroach**, **Radgill**, **Corrodent**, **Brainiac**, **Magnetron** (red + blue alternating + eyes),
  **Notor** (ghostly glow + eyes), **Teletor**, **Watcher** (moth + eyespots), **Hullbreaker** (pulsing),
  **Luxtructosaurus** (when enraged), **Tremorzilla** (powered/retro/tectonic variants), **Deep One** trio,
  **Sea Pig**, **Raycat**, **Vallumraptor**, **Mine Guardian** (eye, closed when asleep).
- **Nucleeper / Gumbeeper energy swirl** — hit either with lightning (`/summon lightning_bolt`) → the charged
  swirl overlay must appear. This one was doubly broken (flag stubbed AND drawing through a path that renders
  nothing), so it is the highest-value single check here.

### B2. Texture / state selection
- **Atlatitan, Grottoceratops, Relicheirus, Subterranodon, Tremorsaurus, Tremorzilla, Vallumraptor** — alt skins.
  Spawn several of each; retro and tectonic variants must appear, not all the default skin.
- **Tremorsaurus named `princess`** (name tag) → princess texture.
- **Caramel cube** — three sizes, each with its own texture AND its own scale, plus the translucent outer shell.
- **Candicorn** — five variants.
- **Sweetish fish / Gummy bear** — red/green/yellow/blue/pink. The gummy bear's stomach colour must match its
  body (that was a second, separate break).
- **Mine guardian** asleep vs awake → sleeping texture.
- **Deep One Knight at noon** → noon texture.

### B3. Nested entities — riders and held mobs
This is the biggest new mechanism. In each case the carried mob must appear **once**, in the right place — if it
appears twice (once in the jaw and once standing where the server put it) the suppression is broken.

- **Ride a Tremorsaurus, Atlatitan, Candicorn, Subterranodon, Tremorzilla** in third person. You should sit on
  the model, not float at a default attachment point.
- **Tremorsaurus grabs a mob in its jaws** — held sideways if the mob is tall.
- **Forsaken picks a mob up** (left and right hand animations).
- **Gummy bear holds a mob.**
- **Relicheirus eats a Trilocaris.**
- **Ride a submarine with a second player/mob aboard** — passengers draw inside the hull.
- **Dismount and check the rider becomes visible again immediately** (the suppression is one-shot per frame; if
  a dismounted mob stays invisible, that is a real bug).

### B4. Procedural geometry (raw quads, all newly re-submitted)
- **Magnetron** — the whole body is per-part blocks; watch it walk and attack (hands rotate). Lightning arcs
  between shoulders/elbows/hands/knees/feet/head, red on one side, blue on the other.
- **Teletor** — energy trails and bolts.
- **Tremorzilla beam** — provoke the beam attack.
- **Raycat** — absorb beam (green cone) toward its target.
- **Mine guardian** — red scan cone toward its target.
- **Ferrouslime** — the translucent gel cube around the heads, and the spikes when it attacks.
- **Candy cane hook** — throw it; the two-tone licorice string must connect it to your hand, in BOTH first and
  third person.
- **Water bolt** (Deep One Mage projectile) and **Sugar staff hex** — both reach real render types now.

### B5. Potion effect overlays (the layer had lost its only attachment point)
Apply to yourself AND to a vanilla mob (a cow) — it attaches to every living renderer now, not just AC ones.
- **Irradiated** (levels 1–2 vs level 3+ blue) — glow + screen effect.
- **Bubbled** — the water shell cube around the entity. Note: the *first-person* fullscreen bubble overlay is
  deliberately NOT ported (see Known gaps).
- **Darkness incarnate** — black translucent overlay.
- **Sugar rush** — only on humanoid models.

### B6. The Notor hologram
- Let a Notor scan a mob → beam cone, then the projected hologram of that mob, spinning.
- Check a **gummy bear** (should project its translucent shell) and a **caramel cube** (sits lower).
- **Hologram projector block** bound to a mob — this was silently dropping every mob display entity.

---

## C. Baby mobs — new this session

Breed or spawn-egg a baby of each and compare to the adult. Before this, all of them drew adult-sized.

| Mob | Expected |
|---|---|
| Raycat, Grottoceratops, Vallumraptor | half size, oversized head |
| Relicheirus, Tremorsaurus | quarter size |
| Subterranodon | ~a third |
| Tremorzilla | small |
| Atlatitan | small, head pivot differs |
| Candicorn | small, **no horn**, longer legs |
| Gummy bear | small (and stomach colour still correct) |

Also: **dinosaur spirit** (the legacy draw path) must still show babies correctly — it is the one thing still
using the old overload.

---

## D. The cave book — partially done

- **Open the cave book.** The 3D book model must now appear and animate (it drew *nothing at all* before).
- **Page text** must render: entry title (outlined), body lines, page numbers, and links (underlined, colour
  changes on hover, greyed when locked).
- **Turn pages left/right**, click a link, go back.
- **KNOWN INCOMPLETE:** the five page *widget* types — image, item, entity, entity-box, crafting recipe — are
  NOT ported and will still draw nothing. Pages that are only text will look right; pages with pictures,
  item icons, mob previews or recipe grids will have blank spaces. This is the remaining book work.

---

## E. Regression pass — previous sessions, never confirmed by eye

### E1. Shaders (all 22 ported, only 4 confirmed)
- **Tesla bulb orb** — translucent, not washed out.
- **Crucible** — liquid, hexagons, and the item beam. The beam must *fade* out at low pulse, not vanish in one
  step.
- **Rainbow**, **void being cloud** — translucent blend.
- **Nucleeper lights**, **ambersol shine**, **eye alpha** — these went the other way (additive → translucent).
- **Sugar staff hex** → purple witch shader (halo is a blurred solid, deliberately).
- **Raygun ray**, **radiation glow**, **gel**, **bubbled** — now reachable through B4/B5.
- Watch the log for `GlProgram` warnings or GL errors during all of this.

### E2. Siren light dye
- Dye a siren light every colour, **including white** — white was the exact bug (`0xFFFFFFFF` == the `-1`
  "never dyed" sentinel), so it must be tested specifically.
- Two siren lights dyed differently, in one view, at the same time (this is also test A1).

### E3. Nuclear furnace
- Place, fuel, and run one. The glow overlay must appear and change with state. It is **not green** — five
  per-state textures with the colour painted in.
- Confirm it does not self-destruct on placement.

### E4. Block entity renderers (10 of 12 still unverified)
Place and watch: gobthumper (two, out of phase — test A1), siren light, crucible, abyssal altar (items sit
partly sunk — that is CORRECT, verified last session, do not report it), conversion crucible, ambersol,
beholder, hologram projector, uranium rod, tesla bulb. Also turn until each is just off-screen while its effect
is still visible — nothing may blink out.

### E5. Fabric — the submarine
Run `:fabric:runClient`. The submarine's first-person hook is a NeoForge event on one side and a mixin on the
other, so it is genuinely two code paths and Fabric has never been ridden.
- Ride a submarine: hull, damage overlay, buttons/sonar flash, floodlights, passengers, water mask (water must
  not draw through the cabin windows).
- **Turn the floodlights ON in first person.** That is the new cabin composite: the hull must appear IN FRONT of
  the water and fog rather than being tinted by them, and must not double-draw. With the lights off, or in third
  person, it goes through the ordinary entity pass as before.
- While there: open the cave book on Fabric too — its PiP renderer is registered by a *mixin* on Fabric and by
  an *event* on NeoForge, so that split needs both sides checked.

---

## Known gaps — expected to be missing, please do not report as bugs

Everything the previous version of this table listed has since been done: the five page widgets, the fullscreen
bubble overlay, the heat tint, the peppermint's hurt flash, the gummy bear's held item, and the submarine's
first-person cabin. The parked-mixin list is down to `ItemFrameRendererMixin`. What is left:

| Thing | Why |
|---|---|
| Spinning peppermint's purple-witch AURA (not the hurt flash, which is back) | `ItemStackRenderState#submit` draws with the item's own render types and offers no hook to redraw it with one of ours |
| Tremorsaurus pops out of view at the screen edge | `Entity#getBoundingBoxForCulling` moved to the renderer; `TremorsaurusRenderer` does not override the new hook yet |
| Underground-cabin icon on a vanilla filled map | Needs `data/alexscaves/map_decoration_type/underground_cabin.json` + an atlas sprite; the 1.21.1 route was a Forge extension method |
| The Watcher possession fullscreen overlay | See the note on `ClientProxy.WATCHER_EFFECT` |
| Magnet head rotation driven from a render event | See the note in `ClientEvents` |
| `ItemFrameRendererMixin` (cave map in an item frame) | The one remaining parked mixin |

`grep -rn "NOTE(26.2-render)"` is the authoritative list; each states its own reason.
