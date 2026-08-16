# Next session — the in-game regression pass

Updated 2026-08-16. Branch `phase-g-fabric-port`.
All three modules compile green under `--rerun-tasks`. Both `:neoforge:runClient` and `:fabric:runClient` boot to
the main menu with no mixin-apply failures and zero missing textures.

**The render marker backlog is at zero,** and with the block tint below, **every colour handler AC had in 1.21.1
is now registered on both loaders.** Everything still missing is a `NOTE(26.2-render)` at the site it affects,
with its own reason; `RENDER_BACKLOG.md` ranks them.

---

## START PROMPT — paste this to begin

> Continue the Alex's Caves 26.2 port on branch `phase-g-fabric-port`.
>
> Read `HANDOFF_NEXT_SESSION.md` first, then `RENDER_BACKLOG.md` (what is left, and the not-a-bug table), and
> the memories `mc-262-api-drift-gotchas` and `alexs-caves-262-port`.
>
> The render backlog is closed — zero `TODO(26.2-render)` markers — and almost nothing from the last three
> sessions has been confirmed by eye. So:
>
> 1. **Work `TEST_LIST.md` end to end in `:neoforge:runClient`**, then `:fabric:runClient` for section E5.
>    Read the game-mode warning at the top first — a creative player cannot be targeted by any mob, which is what
>    made three AI "regressions" look real. Highest-value checks, all new and never seen: the submarine's
>    first-person cabin composite, the four dynamic item tints (§7b), the frosting block tint (§7c — needs a
>    *patch* of blocks, not one), the polarity armour trim, a MagLev minecart's silence, and the jelly bean eat
>    particle's colour.
>
> `RENDER_BACKLOG.md` ranks what is left after that. There is also a separate 12-marker `TODO(26.2-runtime)`
> backlog that has never been touched (maglev minecart interpolation, primordial-armour food bonus, illager
> allying, animated item-name colours).
>
> Audit markers before counting them as work — most of this port's remaining markers have turned out to be stale
> comments above code that already does the job.

---

## What this session did

**The frosting block tint works on Fabric.** It was the top item on the render backlog and the last of AC's
1.21.1 colour handlers that was still NeoForge-only. Unlike item tints, **block tints did NOT go data-driven** —
`BlockColors` is still a code-side `Block → List<BlockTintSource>` indexed by the model's `tintindex` — so there
is no shared id/codec/JSON half and each loader needs its own registration call. The tint itself moved out of
`NeoForgeClientProxy` into `ACBlockTintSources` in `:common`, and both sinks turn out to have literally the same
shape (`List<BlockTintSource>`, `Block...`), so one method reference serves each: NeoForge
`RegisterColorHandlersEvent.BlockTintSources`, Fabric fabric-rendering-v1's `BlockColorRegistry` (which also
queues anything registered before `BlockColors.createDefault`, so entrypoint order does not matter).

Verified with a temporary boot probe on both loaders, since a code-side registration produces no log line of its
own: `getTintSource(state, 0)` returns the shared `ACBlockTintSources` instance for both blocks on both loaders,
and a 256×256 position sweep gives 63 distinct colours — so the Voronoi swirl is live, not degenerate. **All of
them carry alpha `ff`, which matters:** `calculateFrostingColor` returns bare `0xFFFFFF` for ~35% of positions,
so without the forced `ARGB.opaque` most of the block's faces would be *erased* rather than tinted. The pixels
themselves are still unseen — that is `TEST_LIST.md` §7c.

## What the session before it did

Four commits closing the tail, plus two more from what the tail turned up.

1. **`PostEffectRegistry` deleted.** `ACPostTarget` + `ACHologramTarget` had superseded it: the `OutputTarget` on
   each `ACRenderTypes` entry arms its composite when geometry is actually submitted, so the 15
   `renderEffectForNextTick` call sites had nothing left to do. The three `post_effect` JSONs went too.
2. **The submarine's first-person cabin composite works again.** The hook the port was told did not exist is
   `GameRenderer.handAndScreenSubmitNodeStorage` — `renderItemInHand` and `ScreenEffectRenderer` both submit into
   it and `renderLevel` flushes it. **Never confirmed in game; test it first.**
3. **Seven small markers closed.** Three stale cross-references, two non-gaps, one genuine drop recorded properly,
   and two real bugs: the jelly bean eat particle had lost its colour, and the Luxtructosaurus sky darkening was
   missing (now a `SKY_COLOR` environment-attribute layer).
4. **The two unregistered mixins settled** — and they were not the same case. `MinecartSoundInstanceMixin` was a
   lost feature (only the *ridden* minecart was being silenced on a MagLev rail), so it is registered, not
   deleted. `SpriteResourceLoaderMixin` genuinely cannot apply (26.2 made `SpriteResourceLoader` an interface),
   and what it did — putting AC's polarity trim in the armour-trim atlas — is now data.
5. **The three AI regressions are not regressions.** Diffed against `git show 9cf97b2f:`; the goal lists are
   identical and every difference is a correct 26.2 migration. `TEST_LIST.md` §8 now has tests that can pass.
6. **The four dynamic item tints are back** — cave tablet, cave codex, gazing pearl, jelly bean. `ACItemTintSources`
   in `:common` holds four `ItemTintSource` codecs; NeoForge registers them on
   `RegisterColorHandlersEvent.ItemTintSources`, Fabric writes them onto the access-widened
   `ItemTintSources.ID_MAPPER`, and each of the five `items/*.json` opts in with a `tints` array whose index is
   the model layer. Verified end to end: both loaders boot with all four types registered and all five models
   parsing clean. **The colours themselves have not been looked at** — that is `TEST_LIST.md` §7b.
7. **34 missing-texture warnings per boot, gone.** AC shipped a 1.20.1-era override of vanilla's
   `assets/minecraft/atlases/armor_trims.json` listing every vanilla trim at the pre-26.2 `trims/models/armor/`
   root. Atlas sources merge across packs, so it was pure dead weight; deleted in favour of AC's own
   namespaced file. Two orphan `thornwood_leaves` model JSONs for a block that does not exist went with it.

## Build and run

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava --rerun-tasks
./gradlew :neoforge:runClient      # run dir is neoforge/run, NOT neoforge/runs/client
./gradlew :fabric:runClient        # run dir is fabric/runs/client
```

An incremental `:common:compileJava` hides errors in unchanged files; the loader compiles are the real gate and
`--rerun-tasks` is the honest one. Never `gradlew --stop` (machine rule — it kills other projects' running games);
kill a stuck dev client by PID after matching its command line to this project's path.

## Standing cautions, all paid for in this port

- **`ModDev/neoforge262-ref` is the NeoForge-PATCHED tree.** It lies about access modifiers AND about which
  members exist in vanilla at all. Read what `:common` actually compiles against:
  `jar --extract --file common/build/moddev/artifacts/vanilla-26.2-1-sources.jar net/minecraft/<path>.java`
- **Never implement a vanilla INTERFACE from `:common`** — Fabric's API adds methods to some
  (`SubmitNodeCollector` gains `submitCustom`), so it compiles on NeoForge and fails on Fabric. Subclass a
  vanilla CLASS instead, or use a `java.lang.reflect.Proxy`.
- **`submitCustomGeometry` DEFERS**, and that bites twice: the pose, and any per-entity FIELD on a shared model
  (`young`, colour, `straighten`). Re-pose inside the deferred lambda.
- **`submitModel` on a Citadel model draws nothing** (its vanilla root is empty). Use `ACEntityRenderHelper`.
- **A new `:common` client mixin must be listed in BOTH** `common/.../alexscaves.common-client.mixins.json` (bare
  name) and `neoforge/.../alexscaves.mixins.json` (`client.`-prefixed). NeoForge does not load the common config.
  This session found two mixins that were in neither, one of which was a working feature.
- **A renamed vanilla asset path is a missing texture, never an error.** After `minecraft:chain` →
  `iron_chain` last session, this one hit `trims/models/armor/` → `trims/entity/humanoid[_leggings]/`. When a
  vanilla id or path moves, grep the client assets for it too — and read the boot log's
  `Unable to find texture` / `Missing block model` lines, which is how both were finally caught.
- **Audit markers before counting them as work.** Across this port the majority have been stale comments sitting
  above code that already does the job — 79 of 80 in `client/model`, all five lightning-particle markers, and
  five of the last fourteen.
