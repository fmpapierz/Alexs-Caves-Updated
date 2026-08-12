# Next session — what is left

Updated 2026-08-12. Branch `phase-g-fabric-port`. All three modules compile green under `--rerun-tasks`, and
`:neoforge:runClient` boots to the main menu with no mixin-apply failures and no `alexscaves` shader warnings.

The previous plan's three items are done except for one piece. See `TEST_LIST.md` for what to check in game —
none of this session's work has been confirmed by eye yet.

## Done

1. **Entity renderer sweep — complete.** 137 `TODO(26.2-render)` markers across 71 files in
   `client/render/entity` and its layers are now zero. Three defects turned out to be systemic and were fixed
   across the whole tree (missing `super.submit`, shared static models posed before a deferred draw, layers
   submitting Citadel models through `submitModel`). New shared machinery: `ACNestedEntityRenderer` for riders,
   held mobs and the Notor hologram, and `ACEntityRenderHelper.submitLayer`.
2. **Baby models — complete.** Ten models, not seven; the gummy bear was the same bug twice.
3. **Cave book — the subsystem is built and the model and text draw.** `ACBookRenderState` / `ACBookRenderer`,
   the private `GuiGraphicsExtractor.guiRenderState` reached by an `@Accessor` mixin (this is better than the
   AT + access-widener split the old plan assumed — one file, both loaders), and the per-loader registration
   split: `RegisterPictureInPictureRenderersEvent` on NeoForge, a `GuiRenderer` constructor mixin on Fabric.

## 1. The five cave-book page widgets — the one thing left from the old plan

`client/gui/book/widget/`: `ImageWidget`, `ItemWidget`, `EntityWidget`, `EntityBoxWidget`,
`CraftingRecipeWidget` (10 markers). Text-only pages look right; pages with pictures, item icons, mob previews
or recipe grids have blank spaces.

Everything they need is now in place and reachable — this really is stub-filling now, not a subsystem port:

- Their `render(PoseStack, SubmitNodeCollector, float, boolean)` receives a **real** collector, positioned on
  the page (page-local units, ~0..135 across, Y down).
- `ACRenderTypes.getBookWidget(texture, sepia)` is a real, working render type built for exactly this — and it
  is what finally makes the `sepia` branches in ~10 entity renderers reachable.
- Raw quads: `submitCustomGeometry`; text: `submitText` (see `PageRenderer`); entities:
  `ACNestedEntityRenderer`; items: `ItemStackRenderState` via the `ItemModelResolver`; recipes:
  `level.recipeAccess()` (`Minecraft#level.getRecipeManager()` is gone).
- `TagParser.parseTag` and `readAdditionalSaveData` both moved to the ValueInput API — `EntityWidget` builds its
  display entity from NBT, so look at how `client/render/blockentity/HologramProjectorBlockRenderer` already
  loads one.

## 2. The parked client mixins — 18 markers in `mixin/client`

The genuinely hard ones, untouched: `CameraMixin` (mag camera / shake), `GameRendererMixin`,
`LevelRendererMixin` (sky, mostly obsolete), `ItemFrameRendererMixin` (cave map in a frame), `ClientLevelMixin`
(obsolete). Two things this session deliberately left undone depend on the same missing hook — a screen-space
overlay pass — and are documented as `NOTE(26.2-render)` at their source: the bubbled first-person overlay and
the submarine's first-person second pass.

## 3. Loose ends worth a look

- `client/render/misc/BlockColorFinder`, `item/RaygunRenderHelper` (the ray quads), `item/ACItemstackRenderer`
  (dreadbow nocked arrow), `blockentity/AmbersolBlockRenderer` (its shine is still stock `lightning()`),
  `gui/ColorBlitHelper` and `SpelunkeryTableScreen` (hand-built quads).
- `fabric/runs/` still has 14 tracked files that show up modified after every run. A `git rm --cached` plus a
  `.gitignore` entry would stop the noise.

## Build and run

```
cd "C:/Users/warwa/ModDev/Alex's Caves/Alex's Caves 26.2"
export JAVA_HOME="C:/Users/warwa/ModDev/_toolchain/jdk-25.0.3+9"
./gradlew :common:compileJava :neoforge:compileJava :fabric:compileJava --rerun-tasks
./gradlew :neoforge:runClient      # or :fabric:runClient
```

An incremental `:common:compileJava` hides errors in unchanged files; the loader compiles are the real gate and
`--rerun-tasks` is the honest one. Never `gradlew --stop` (machine rule — it kills other projects' running games).

## Two standing cautions, both sharper than before

- **`ModDev/neoforge262-ref` is the NeoForge-PATCHED tree.** It lies about access modifiers *and* about which
  members exist in vanilla at all. `EntityRenderState.partialTick` is a NeoForge patch and broke the Fabric
  build; `LivingEntityRenderer#addLayer` is `public` there and `protected final` in vanilla. When it matters,
  read what `:common` actually compiles against:
  `jar --extract --file common/build/moddev/artifacts/vanilla-26.2-1-sources.jar net/minecraft/<path>.java`.
- **Audit markers before counting them as work** — and equally, do not trust an already-"ported" line just
  because it has no marker. Seven layers that looked done were submitting Citadel models through `submitModel`
  and drawing nothing at all.

## New client mixins must be registered in BOTH configs

Any `:common` client mixin goes in `common/.../alexscaves.common-client.mixins.json` (bare name, for Fabric)
AND `neoforge/.../alexscaves.mixins.json` (`client.`-prefixed) — NeoForge does not load the common config.
