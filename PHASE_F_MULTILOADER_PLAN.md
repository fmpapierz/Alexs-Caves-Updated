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

---

## PROGRESS LOG

**Done + verified (branch `phase-f-multiloader`):**
- **F1 scaffold** (`b34bb67`) — buildSrc convention plugins + 3-module layout; all 1019 src files git-mv'd into `neoforge/` (working build preserved); mods.toml → resources/META-INF with expandProps tokens. `:neoforge:compileJava` green.
- **F2a resources → common** (`0feb88d`) — assets/data/pack.mcmeta moved to `common/`, shared via `processResources{from(commonResources)}`. `:neoforge:runServer` boots clean (`Done`, 0 datapack errors, world gens from common resources).
- **F3 platform-services foundation** (`10ce6a7`) — `common.platform.Services`/`IPlatformHelper` + NeoForge/Fabric impls + META-INF/services. First real code in `:common`. runServer logs `booting on platform NeoForge (development environment)` → ServiceLoader resolves at runtime. Architectural risk de-risked.

**Coupling map** (neoforge/src/main/java, 1019 files): 156 import `net.neoforged.*`, 189 import citadel, **701 import neither** (but most reference the ~35 `AC*Registry` hub classes). Top NeoForge areas: registries 89, `distmarker` 88 (`@OnlyIn`), common 21, entity 18, network.handling 17, fluids 10, bus.api 10.

- **F4 Registrar abstraction** (`cc4221e`, `031cacc`) — common `RegistrationProvider`/`RegistryObject`/`IRegistrationFactory` + `Registration.create` + `Services.REGISTRATION`; NeoForge DeferredRegister impl + `NeoForgeRegistration.finishRegistration` bus-bridge; Fabric `Registry.register` impl. **All 18 vanilla-registry AC registries converted** (NeoForge-only ones kept on DeferredRegister). Ripple: RegistryObject isn't a (sealed) Holder → `.asHolder()` at ~15 sites; block-item subclasses `DeferredHolder<Block>`→`Supplier<Block>`. Boots clean.
- **F5a first code-in-common batch** (`863acd9`) — moved **120 standalone AC classes** (zero neoforge/citadel/non-platform-AC refs) neoforge→common via a compile-revert convergence loop. Added `compileOnly jsr305` to multiloader-common (javax.annotation absent on Loom classpath). :common = 126 java. All 3 modules green; neoforge boots `Done (0.375s)`.

**NEXT = Citadel vendoring (dominant blocker, 189 files).** The registries (the hub) import Citadel `BlockItemWithSupplier`, so they + the ~500 files referencing them can't move until Citadel is in common. Vendor a renamed-package subset (animation core is small/self-contained; models are client; pathfinding/collision/tick/surfacerules are server) from `ModDev/Alex's Mobs/Citadel 26.2`. Then move registries + remaining files (compile-revert loop), then abstract event bus / network / fluids / `@OnlyIn`, then Fabric impls.

**Proven move-to-common mechanic:** `git mv` no-neoforge/no-citadel files to same package path under `common/src/main/java`, loop `:common:compileJava` reverting erroring files until green, then verify neoforge+fabric+runServer.

**26.2 build gotchas:** loom needs NO mappings dep + plain `implementation` + `useLegacyMixinAp=false` (26.2 unobfuscated); AW header must be `official` namespace; `FMLLoader.getCurrent().isProduction()` (instance-based); `ResourceKey.identifier()` (was `.location()`); vanilla `Holder` is SEALED (only NeoForge unseals it); JSR-305 absent on Loom classpath; a loader module needs ≥1 own java source.
