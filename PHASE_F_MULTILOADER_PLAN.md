# Phase F — Multiloader split (common / neoforge / fabric)

Executed on branch **`phase-f-multiloader`**. The working, polished single-module NeoForge 26.2 build lives on **`port-26.2`** (compiles + boots clean) — keep it as the safety net.

## Approach (mirror your Botany Pots 26.2 template — Darkhax multiloader, no Architectury)
- **common/** — `net.neoforged.moddev` with `neoFormVersion = 26.2-1` (vanilla MC only, NO loader). Exposes `commonJava`/`commonResources` configs consumed by the loaders. ~90% of code + all resources live here.
- **neoforge/** — `multiloader-loader` + `net.neoforged.moddev` (`version = 26.2.0.7-beta`). Keeps mods.toml, accesstransformer.cfg, enumextensions.json, NeoForge-only mixins + platform impls. Depends on Citadel-26.2 (mavenLocal) + JEI-neoforge.
- **fabric/** — `multiloader-loader` + `fabric-loom` (`1.16-SNAPSHOT`). New fabric.mod.json + `.accesswidener` (translate the AT), fabric-api `0.153.0+26.2`, loader `0.19.3`, jei-fabric. Needs **vendored Citadel**.
- buildSrc: copy `multiloader-common.gradle` + `multiloader-loader.gradle` from `ModDev/Botany Pots/Botany Pots 26.2/buildSrc` (drop the Darkhax-specific plugins: patreon/discord/secret-loader/version-checker/readme-update/git-changelog/build-number).

## Incremental strategy (keep a GREEN build throughout — do NOT big-bang)
1. **Scaffold** the 3 modules + settings.gradle + buildSrc. Put ALL current `src/main` into **neoforge/** first (it compiles as-is = the working build). common/ + fabric/ start minimal.
2. **Move code neoforge → common in dependency order**, lowest-coupling first (resources → data-only classes → registries → blocks/items → entities/AI → worldgen → events → networking → client). After each move, common must compile against NeoForm (vanilla only). Where a file uses a NeoForge API with no vanilla equivalent, introduce a **platform service** (`interface FooService` in common + `NeoForgeFooService` impl in neoforge, loaded via Java `ServiceLoader` / a `Services.load()` helper).
3. **NeoForge-only surfaces to abstract** (from the assessment; ~186 files): `DeferredRegister`/`DeferredHolder`/`NeoForgeRegistries` (→ common Registrar service), the mod-bus lifecycle + `@SubscribeEvent` game events (→ common event bus / per-loader dispatch), `network.handling`/`PacketDistributor` (→ common NetworkChannel service), `FluidType` + `FluidInteractionRegistry` (Fabric Fluid API is totally different — hardest), `AttachmentType` (→ Cardinal Components or custom), `ModConfigSpec` (→ Forge Config API Port or Cloth), `IClientItemExtensions`/`IClientFluidTypeExtensions`, `ItemAbilities`, GLM registry, `RegisterTicketControllers`, enum extensions (per-loader mixins), the 26.2 `.setId` registration (already done — keep it in the registrar).
4. **Vendor Citadel into common** (user chose this): copy the needed subset (`animation.*`, `client.model.AdvancedEntityModel`/`AdvancedModelBox`/`BasicEntityModel`/`ModelAnimator`, `server.entity` pathfinding/collision, `SurfaceRulesManager`, post-effect stubs) under a **renamed package** into common; reproduce Citadel's mixins as AC-owned. NeoForge can still delegate to real Citadel initially; Fabric uses the vendored copy. Source to copy from: `ModDev/Alex's Mobs/Citadel 26.2/src/main/java/com/github/alexthe666/citadel`.
5. **Fabric implementations**: every platform service's Fabric impl + Fabric API event callbacks + the ~23 no-callback vanilla mixins + FluidVariant fluids + Cardinal attachments + config + biome-modification API + client render handlers + PartEntity impl. Then Fabric parity testing.

## Verify each step
`JAVA_HOME=ModDev/_toolchain/jdk-25.0.3+9`; `./gradlew :common:compileJava :neoforge:compileJava` (green after each move), then `:neoforge:runServer` (still `Done`), finally `:fabric:compileJava` + `:fabric:runServer`.

## Effort
Realistically multi-week. NeoForge side of the split (steps 1–3) is mechanical/lower-risk; Fabric (steps 4–5, esp. FluidType + Citadel + render parity) is the XL long pole. See repo `MULTILOADER_PORT_PLAN.md` for the fuller subsystem breakdown.
