# Next session — finish the tail, then regression-test

Updated 2026-08-12. Branch `phase-g-fabric-port`, HEAD `15ab43ca`. Working tree clean.
All three modules compile green under `--rerun-tasks`. `:neoforge:runClient` boots with no mixin-apply failures
and no `alexscaves` shader warnings.

---

## START PROMPT — paste this to begin

> Continue the Alex's Caves 26.2 port on branch `phase-g-fabric-port`.
>
> Read `HANDOFF_NEXT_SESSION.md` first (it is the plan, in order), then `RENDER_BACKLOG.md` for what is left and
> the not-a-bug table, and the memories `mc-262-api-drift-gotchas` and `alexs-caves-262-port`.
>
> The working tree is clean and all three modules compile green. Do these in order, committing each as its own
> change and keeping the build green between them:
>
> 1. **Settle `PostEffectRegistry`** (6 markers, `citadel/client/shader/`). Decide whether `ACPostTarget` +
>    `ACInternalShaders` have superseded it entirely. If they have, delete it and its call sites and say so; if
>    they have not, rebuild it on 26.2's `ShaderManager`/FrameGraph. Do not leave it as no-ops a third time.
> 2. **The remaining 9 markers** — see the table below. Each is a one-liner or a small, bounded port.
> 3. **Verify the three AI regressions** an agent fixed but nobody has confirmed in game: Tremorsaurus attacking
>    villagers, Forsaken picking mobs up, gummy bear attacking and holding. These are server-side goals, not
>    rendering. If they still fail, diagnose against `git show 9cf97b2f:` originals.
> 4. **Delete the dead mixins** `MinecartSoundInstanceMixin` and `SpriteResourceLoaderMixin` — both are on disk
>    but registered in no config on either loader, so they have never applied since Phase G. Confirm that before
>    deleting.
>
> Then run `:neoforge:runClient` and work `TEST_LIST.md` end to end as a full regression pass, and also run
> `:fabric:runClient` for section E5. Report what passed, what failed, and what you could not reach.
>
> If something genuinely cannot be ported, say so explicitly with the reason rather than leaving it silently
> stubbed — and audit markers before counting them as work, since most of this port's remaining markers have
> turned out to be stale comments above code that already does the job.

---

## What state the render layer is in

The three-item plan from the last handoff is **done**: the entity renderer sweep (137 markers → 0), the baby
models (10, not 7), and the cave book — which went the whole way to a working picture-in-picture subsystem with
the page widgets, not just the foundation.

Since then the backlog went 78 → **15 markers**, plus **24 `NOTE(26.2-render)`** comments recording what genuinely
cannot be expressed in 26.2. The parked-mixin list went from 5 entries to 1.

Confirmed working in game by the user: cave book (model, text, page numbers, links, shading), the chain textures,
Teletor, Vallumraptor, baby mobs, entity renderers, Darkness Incarnate.

## 1. The 15 remaining markers

| Where | Count | What |
|---|---|---|
| `citadel/client/shader/PostEffectRegistry` | 6 | Vendored Citadel post-chain system, currently no-ops. **Probably superseded by `ACPostTarget`** — the shader session rebuilt the two effects that needed it (radiation glow, purple witch halo) as hand-run chains. Confirm, then delete or rebuild. |
| `mixin/client/GameRendererMixin` | 1 | The submarine's first-person cabin composite (see below). |
| `citadel/.../raycoms/AdvancedPathNavigate` | 1 | `DebugPackets.sendPathFindingPacket` — debug only, probably deletable. |
| `citadel/.../raycoms/ChunkCache` | 1 | `BlockAndTintGetter.getShade` removed. |
| `client/particle/JellyBeanEatParticle` | 1 | `Minecraft#getItemColors()` removed; 26.2 route is the item's own tint sources. |
| `client/sound/SubmarineSound` | 1 | One-liner. |
| `client/render/ACRenderTypes` | 1 | A comment referring to two other markers; stale once those are closed. |
| `mixin/client/ClientLevelMixin` | 1 | Cross-reference comment. |
| `server/.../ConfectionOvenBlockEntity` | 1 | Cross-reference to the gingerbread team overlay. |
| `mixin/client/GameRendererMixin` | 1 | Nuke-sky darkening anchor. |

## 2. Known-blocked, documented at the source

- **Submarine first-person cabin composite.** The submarine itself renders in first person through the ordinary
  entity pass; what is missing is compositing the cabin ON TOP. `ScreenEffectRenderer` (which is how the bubbled
  overlay got fixed) serves 2D screen quads only — the cabin is level-space 3D, so this needs a level-render
  submit hook that 26.2 does not expose. Smallest remaining gap.
- The other 23 `NOTE(26.2-render)` comments each state their own reason. `grep -rn "NOTE(26.2-render)"` to list.

## 3. Not render, but outstanding

Three AI regressions found in play testing, fixed by an agent but **never confirmed in game**:

- Tremorsaurus does not attack villagers (blocks testing its held-mob-in-jaw layer).
- Forsaken attacks but never picks mobs up (blocks its held-mob layer).
- Gummy bear does not attack or hold.

Evidence they are server-side and not render: the Relicheirus DOES eat a Trilocaris and that layer renders
correctly, so the nested-entity path is sound.

## Build and run

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava --rerun-tasks
./gradlew :neoforge:runClient      # or :fabric:runClient
```

An incremental `:common:compileJava` hides errors in unchanged files; the loader compiles are the real gate and
`--rerun-tasks` is the honest one. Never `gradlew --stop` (machine rule — it kills other projects' running games).

## Standing cautions, all paid for in this port

- **`ModDev/neoforge262-ref` is the NeoForge-PATCHED tree.** It lies about access modifiers AND about which members
  exist in vanilla at all (`EntityRenderState.partialTick` is a NeoForge patch and broke the Fabric build;
  `LivingEntityRenderer#addLayer` is public there, `protected final` in vanilla). Read what `:common` actually
  compiles against:
  `jar --extract --file common/build/moddev/artifacts/vanilla-26.2-1-sources.jar net/minecraft/<path>.java`
- **Never implement a vanilla INTERFACE from `:common`** — Fabric's API adds methods to some (`SubmitNodeCollector`
  gains `submitCustom`), so it compiles on NeoForge and fails on Fabric. Subclass a vanilla CLASS instead, or use a
  `java.lang.reflect.Proxy`.
- **`submitCustomGeometry` DEFERS**, and that bites twice: the pose, and any per-entity FIELD on a shared model
  (`young`, colour, `straighten`). Re-pose inside the deferred lambda.
- **`submitModel` on a Citadel model draws nothing** (its vanilla root is empty). Use `ACEntityRenderHelper`.
- **A new `:common` client mixin must be listed in BOTH** `common/.../alexscaves.common-client.mixins.json` (bare
  name) and `neoforge/.../alexscaves.mixins.json` (`client.`-prefixed). NeoForge does not load the common config.
- **Audit markers before counting them as work.** Across this port the majority have been stale comments sitting
  above code that already does the job — 79 of 80 in `client/model`, and all five lightning-particle markers.
