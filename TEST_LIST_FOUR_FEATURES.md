# Test list — the four features ported this session

Branch `phase-g-fabric-port`. All three modules compile green under `--rerun-tasks`; `:fabric:runServer` reaches
`Done (0.265s)!` with **zero** mixin failures (the batch proof, with the common config at `defaultRequire: 1`);
both clients boot to the main menu with **zero** missing textures and **zero** mixin failures.

**Nothing below is confirmed by eye yet.** That is what this list is for.

---

## Read this first — two things that will save you time

**Get out of creative for anything involving a Watcher.** A creative player is invulnerable,
`LivingEntity#canBeSeenAsEnemy` is false for an invulnerable entity, and every targeting goal runs through
`TargetingConditions` — so **no mob will ever target a creative player**, and a Watcher that will not target you
will never possess you. Use `/gamemode survival` for §1. Everything else is fine in creative.

**A broken post-effect chain does NOT fail silently — it kicks you to the title screen.** If §1 has a bad JSON or
bad GLSL, `ShaderManager#getPostChain` catches the compile error and calls `Minecraft#triggerResourcePackRecovery`,
which either hard-crashes, disconnects you to the title screen with a pack-failure toast, **or wipes and saves
`options.txt`**. So: if the client drops to the title the instant a Watcher takes your camera, that is the
diagnosis, not a random crash — look for `Failed to load post chain: alexscaves:watcher_perspective` just above the
recovery in the log. I have already backed both `options.txt` files up to the session scratchpad in case the third
branch fires.

---

## §1. The Watcher "bubble" — `alexscaves:watcher_perspective` (BOTH loaders)

The one you asked for by name. This is a **separate feature** from the red flash: the red flash
(`watcher_effect.png`, a flat opaque dark red) is the `ACHudHandler.drawWatcherPossession` overlay that landed last
session and is already working. The bubble is the full-screen post chain.

### 1.1 The bubble appears
1. `/gamemode survival`
2. Dig or find a dark spot, then `/summon alexscaves:watcher ~ ~ ~5`
3. Wait for it to take your camera.

- **Working:** the whole screen picks up a warm orange/peach cast, and the image goes soft toward the edges — the
  centre of the screen stays pin-sharp, the periphery blurs and *brightens*, strongest in the four corners. A
  glowing warm halo, not a grey smear. It stays for the entire possession and updates live as you turn.
- **Broken:** the screen looks normal apart from the red flash — no warm cast, corners as sharp as the centre. Or
  (see the warning above) **you get dumped to the title screen**. Either way, grep the log for
  `Failed to parse post chain at alexscaves:watcher_perspective` (JSON shape),
  `Failed to compile post processing pipeline alexscaves:watcher_perspective/2` (bad GLSL in `watcher_blur.fsh` —
  pass 2 is ours; 0 and 1 are box_blur, 3 is blit), or a Mixin `InvalidAccessorException` on `GameRendererAccessor`.

### 1.2 The falloff is radial and matches the screen shape
While possessed, put a high-contrast edge (a torch, or sky against a cave ceiling) in the centre of the screen and
turn your head until it reaches a corner.

- **Working:** crisp in the middle, progressively softer and brighter as it travels out, maximum in the corner.
  Smooth and radial — **no visible ring or hard boundary**.
- **Broken:** the *whole* screen is uniformly blurred → the centre is not cancelling, i.e. `SamplerInfo.InSize` is
  reading garbage. Or the falloff is a stretched oval that does not match the window → the aspect ratio is wrong;
  resize the window away from 16:9 to confirm.

### 1.3 It survives a stomp (⚠️ NOT the F5 test)
The obvious test — press F5 — **proves nothing here**, and I want to be explicit about that so a pass does not
mislead you. AC's own `OptionsMixin` forces the camera type back to `FIRST_PERSON` whenever the camera entity is a
`PossessesCamera`, so the first/third-person boundary is never crossed and vanilla's `checkEntityPostEffect` is
never reached. F5 will look fine whether or not the per-tick re-assert works.

Do this instead: **bind the "Toggle Spectator Shader Effects" key first** (vanilla ships it unbound), then press it
while possessed.

- **Working:** the bubble stays, or blinks off for at most one frame and comes straight back. That is the per-tick
  re-assert beating `GameRenderer#togglePostEffect` by one tick.
- **Broken:** the bubble goes off and stays off for the rest of the possession.

The other genuine stomp is possession *start* itself (`Minecraft#setCameraEntity` → `checkEntityPostEffect` clears
any effect whose camera entity is not a creeper/spider/enderman), and §1.1 already covers that.

### 1.4 It releases cleanly
End the possession — `/kill @e[type=alexscaves:watcher]`, or let it break naturally.

- **Working:** warm cast and blurred rim gone within a tick; screen bit-for-bit ordinary.
- **Broken:** tint or softness lingers after the Watcher is gone (the release branch never fired), or the screen
  goes black/garbled (chain still bound with its targets torn down).

### 1.5 Second trigger — Darkness Incarnate
This is **restored 1.21.1 behaviour, not a bonus I invented**: I recovered the original driver from git and its
predicate is `(firstPerson && PossessesCamera) || (LivingEntity && hasEffect(DARKNESS_INCARNATE))`.
With no Watcher anywhere: `/effect give @s alexscaves:darkness_incarnate 30 1`

- **Working:** the same bubble for 30 seconds, **at any camera type including third person**, clearing itself when
  the effect expires.
- **Broken:** nothing happens. Not fatal to the headline feature — tell me and I will trim it.

### 1.6 We do not stomp anyone else's effect
With no Watcher and no Darkness Incarnate: `/gamemode spectator`, then left-click a creeper, then a spider.

- **Working:** vanilla's green creeper filter and then the spider filter appear untouched.
- **Broken:** either filter is missing, or flickers once per tick — our release branch is firing on effects we did
  not install.

### 1.7 Log is silent
Filter the client log for `watcher_perspective` and `post`.
- **Working:** silence. The chain is pure data — `ShaderManager` discovers `post_effect/*.json` from the resource
  pack, no mod code involved and nothing to register.

**Known, deliberate, not a bug:** the rim is *bright*. At 16:9 the corner is the sharp image plus roughly 2× the
blurred image before the warm modulate. That overshoot is the 1.21.1 original's and is what makes the rim glow
rather than smear. If it reads as blown out, say so — it is one number in `watcher_blur.fsh` or the
`ColorModulate`, no Java.
**Also not a bug:** the falloff does not track your FOV slider. It never did — nothing in AC *or* Citadel ever
wrote that `_FOV` uniform, so it sat at 70.0 for every player in 1.21.1 too.

---

## §2. Item magnetism (BOTH loaders — this is the one where Fabric had *nothing*)

The diagnosis: **Fabric had no magnetic entity layer at all.** `MagnetUtil.tickMagnetism` had no caller, nothing
implemented the duck, so every read was `Vec3.ZERO`. The only live force was `MagnetBlockEntity.pushEntity` — a
flat, unaccumulated `0.2`/tick impulse inside a **one-block beam**. That is exactly why you saw "sometimes
attracts" and "several behave worse than one".

### 2.1 One ingot
Place a scarlet magnet block facing up, power it with a lever, drop **one** iron ingot in the beam. Watch ~15s.
- **Working:** homes smoothly and settles — one converging pull.
- **Broken:** lurches, overshoots, orbits, or bobs on a fixed rhythm → the accumulator is not running, i.e.
  `EntityMagnetismMixin` is not applying on that loader.

### 2.2 Eight ingots — **this is your reported regression**
Same rig, drop **eight** at once.
- **Working:** all eight behave like the single one did — they converge and settle together, no more violent as a
  group than alone.
- **Broken:** they visibly disagree and lurch out of phase with each other. (Vanilla's resting-item optimisation in
  `ItemEntity.tick` skips `move()` on `(tickCount + getId()) % 4 != 0` — **phased by entity id** — so without the
  per-entity accumulator each ingot lurches on its own tick. That is the mechanism behind "worse with several".)

### 2.3 POI magnets with **no magnet block present** — the path that was 100% dead on Fabric
Clean area, no magnet block anywhere. Place a **block of scarlet neodymium** (attracting) and, a few blocks away, a
**block of azure neodymium** (repelling). Drop iron ingots within 5 blocks, from several directions and distances.
- **Working:** pulled toward scarlet, pushed from azure, **from any direction**, with a clear distance falloff that
  weakens toward the 5-block edge. Fabric and NeoForge identical.
- **Broken on Fabric = nothing happens at all.** These are POI-driven and read *only* inside `tickMagnetism`. Force
  in one direction only, or an abrupt cutoff instead of a falloff, means you are still feeling the old one-block beam.

### 2.4 Competing sources
Two powered magnets pointed at one ingot; then an attracting and a repelling neodymium block either side of one ingot.
- **Working:** it settles into an equilibrium.
- **Broken:** accelerates away, or oscillates with growing amplitude → sources summing linearly.

### 2.5 NeoForge no-double-tick check
`ItemEntityMixin` was **deleted**, because `ItemEntity.tick()` calls `super.tick()` in both the vanilla and the
patched jar — so it had been applying magnetism a *second* time on top of `Entity#tick`.
Drop one ingot into a powered beam on the old build, then the same drop on this build.
- **Working:** the new one moves **noticeably less violently**.
- **Broken:** identical → the mixin was not actually removed from the config.

### 2.6 Player pull — **upstream behaviour, do not report as a bug**
Hold an iron ingot in your **main hand** near a powered magnet; then put it in your inventory and repeat.
- **Working:** held (any equipment slot, including offhand) you get yanked; in the inventory you do not. Fabric
  matches NeoForge. `isDynamicallyMagnetic(entity, legsOnly=false)` iterates all `EquipmentSlot` values, and
  `#c:ingots/iron` is in `ferromagnetic_items`. This is 1.21.1 behaviour verbatim.

### 2.7 Walk on magnets — ⚠️ **expect a Fabric divergence here**
Enable `walkingOnMagnets`, wear iron boots, walk onto a magnetic-attachable block on a **wall**, then a **ceiling**.
- **Working (walls, both loaders):** bounding box rotates, eye position shifts to the attachment face, look
  controls and body rotation reorient, jumping off detaches and resets the pose.
- **Known broken on Fabric (ceilings especially):** the **eye height** is still wrong. The eye-height half of this
  feature is a NeoForge-only `EntityEvent.Size` handler, and that event exists only because NeoForge *patches*
  `Entity#refreshDimensions` to fire it — vanilla has no such hook, so `:common` and Fabric never got one. This was
  outside the patch I was handed; it is now written up as item 9 in `RENDER_BACKLOG.md`. **Please report what it
  actually looks like** so I can size the fix.
- If the camera **pitch flips the wrong way** when attached, that is a different bug: `turn(DD)`'s first argument is
  yaw and the second is pitch, and `turnEntityOnMagnet` must be handed `(pitch, yaw)`.

### 2.8 Minecarts now move (new on NeoForge, watch for imbalance)
The old code had a `supportsMagneticData()` gate that silently denied magnetism to anything that was not a
`LivingEntity`/`ItemEntity`/`FallingBlockEntity`. Minecarts are in `ferromagnetic_entities` but are none of those,
so **on NeoForge they have been reading zero delta forever**. That gate is gone.
- Put a minecart near a powered magnet. It should now respond. Tell me if it feels wildly unbalanced.

### 2.9 Packet rate (dedicated server only — an integrated server will not show this honestly)
~20 iron ingots on the ground inside a large scarlet neodymium node, one in hand. Watch F3 network and server tick.
- **Working:** at most one magnetic packet per entity per tick. The old code sent three per magnet POI per entity
  per tick — dozens, times the entity count.
- **Broken:** traffic or tick time spikes with the ingot count.

**One behaviour change on NeoForge worth knowing:** magnetic state moved from a serialised, copy-on-death
`AttachmentType` to plain mixin fields, so it no longer persists across save/load or death. That *restores*
upstream 1.21.1, which used `SynchedEntityData` and also did not persist. Existing worlds carry a stale
`magnetic_data` tag; NeoForge drops unknown attachments, so it is cosmetic.

---

## §3. JEI nuclear furnace category (**NeoForge only** — `:fabric` has no JEI plugin)

JEI 30.2.0.15 is `runtimeOnly` on `:neoforge`, and the boot log confirms it loaded, so this is testable in the dev
client you have open. Root cause was that `registerRecipes` built an **empty** list and registered it, and JEI drops
a category with zero recipes. 26.2 made `RecipeManager` server-only; the client's recipes now arrive over the
network as a `RecipeMap` on `RecipesReceivedEvent`.

1. Open a single-player world, open JEI, search `nuclear` or click the **Nuclear Furnace Component**.
   - **Working:** a **Nuclear Blasting** category appears, with recipes in it, **as a separate tab from JEI's own
     Blasting**.
   - **Broken:** still no category → the client lookup found nothing. Merged into JEI's Blasting tab → the uid trap
     (`IRecipeHolderType.create(vanillaRecipeType)` derives `minecraft:blasting`); we use the `Identifier` overload.
2. In each entry, check the **right-hand output slot**.
   - **Working:** shows the smelted result.
   - **Broken:** empty. (`SingleItemRecipe.result()` is `protected`; the result is reached through
     `AbstractCookingRecipe#display()`'s `FurnaceRecipeDisplay#result()` `SlotDisplay`.)
3. Check the **category panel artwork** on both the Nuclear Blasting tab **and the Spelunkery Table tab**.
   - **Working:** both draw their full background panel, not floating slots on a bare background.
   - This is a **deviation I made deliberately**: JEI 27 removed `IRecipeCategory#getBackground`, so neither panel
     was being drawn. The nuclear one had to be fixed for this feature; I fixed the Spelunkery one too rather than
     ship one tab with artwork and one without.
4. Look up **Cave Map** in JEI.
   - **Working:** the scroll in the centre of the 3×3 is a Cave Codex showing the **matching** biome, and it differs
     between the per-biome entries.
   - **Broken:** generic/blank codex. (A 26.2 `Ingredient` is a bare `HolderSet<Item>` and structurally cannot carry
     the `CAVE_BIOME` component; JEI's shaped-recipe builder takes a `SlotDisplay` per slot, which can.)
5. Look up **Alex's Meal**. Its shapeless crafting recipe must **not** be listed.
6. Bookmark a nuclear furnace recipe (default `A`), quit to title, rejoin. The bookmark must survive.
7. Log check: `Caught an error from mod plugin` and
   `Failed to load: com.github.alexmodguy.alexscaves.compat.jei.AlexsCavesPlugin` must both be **absent** — JEI
   swallows a throw from a plugin and merely logs it, so a missing category could otherwise look like a code bug.
   *(Already checked on this boot: both absent.)*

**Known limit, not a bug:** on a **stock vanilla server** the category is empty — NeoForge posts an explicitly
empty `RecipeMap` there, and JEI's own Crafting/Smelting categories are empty too.
**Known limit, inherent:** `nuclear_furnace_custom_type` lives in `ModConfig.Type.COMMON`, which NeoForge does not
sync. On a multiplayer server whose `alexscaves-general.toml` disagrees with the client's, the category can show
the wrong contents. Single-player and matching-config servers are unaffected.

---

## §4. Fabric rarity name colours (**Fabric only** — NeoForge already correct, check it did not regress)

### 4.1 The colours (Fabric client, creative)
`/give` each of these and read the **tooltip title** and the **hotbar pop-up name**:

| Colour | Items |
|---|---|
| **Sweet pink `0xFF8ACD`** (not light purple) | `sundae`, `sweet_tooth`, `sack_of_sating`, `music_disc_tasty` |
| **Dark red** | `tectonic_shard`, `extinction_spear`, `desolate_dagger`, `pure_darkness`, `hood_of_darkness`, `cloak_of_darkness`, `darkened_apple`, `dreadbow` |
| **Green** | `music_disc_fusion`, `tremorzilla_egg` |
| **Animated rainbow** | `radiant_essence`, `licowitch_radiant_essence`, `alex_meal` |

- **Broken:** any of them is EPIC light-purple → that item is missing from its tag file. The two easiest to get
  wrong are **`licowitch_radiant_essence`** (rainbow) and **`tremorzilla_egg`** (nuclear — it is indirect, a block
  item via `ACBlockRegistry.getBlockSupplier` case 8, so it is the one most likely to have been dropped).

### 4.2 The animation is live, not baked
`/give @s alexscaves:alex_meal` — the name must **cycle through the spectrum**, ~5 s per loop, in **both** the
tooltip and the hotbar pop-up. A static rainbow-ish colour means the operator is being evaluated once.

### 4.3 The third site — the bracketed chat/toast form
Pick up a sundae with a **full inventory** so the pickup toast renders `getDisplayName`; the `[Sundae]` link must be
pink too. (This is `ItemStack#getDisplayName`, the site neither of the other two tests covers.)

### 4.4 Italic guard
`/give @s alexscaves:sundae[custom_name='"Test"']` — must be pink **and** italic, not pink-only.

### 4.5 NeoForge did not regress
Run the same `/give`s on the NeoForge client. Nothing should change at all — the mixins are Fabric-only and are not
in `alexscaves.mixins.json`. Sundae still pink, `alex_meal` still animating.

**Known divergence, deliberate and now documented in code:** on Fabric the tag outranks an explicitly overridden
rarity component. `/give @s alexscaves:sundae[minecraft:rarity="common"]` is **pink on Fabric, white on NeoForge**.
The normal case (vanilla's enchantment rarity bump) behaves the same on both.

---

## What I did NOT do, and why

- **The magnet eye-height hook** (§2.7) — a NeoForge-only `EntityEvent.Size` handler with no `:common` equivalent.
  Explicitly listed as an optional follow-up in the patch I was handed; it needs a new injection on
  `Entity#refreshDimensions`, which is not something to bolt on untested at the end of a session. Backlog item 9.
- **`WatcherPossessionAccessor` is `:neoforge`-only**, so the possession damage-immunity silently does nothing on
  Fabric (`FabricCommonEvents.java:201`'s `instanceof` is always false). Found while reading the possession code;
  it is a fifth feature, not one of the four. Backlog item 10, and I have left you a task chip for it.
- **`submarine_light.json` and `sugar_rush.json`** are still pre-26.2 chains. `watcher_perspective` is now the
  worked example for porting them. (`sepia.json` in the same folder is *dead*, not unported — the book GUI's sepia
  pass became a render type.)
