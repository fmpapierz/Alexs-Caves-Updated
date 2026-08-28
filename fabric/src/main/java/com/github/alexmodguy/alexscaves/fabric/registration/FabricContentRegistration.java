package com.github.alexmodguy.alexscaves.fabric.registration;

import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.blockentity.ACBlockEntityRegistry;
import com.github.alexmodguy.alexscaves.server.block.poi.ACPOIRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityDataRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.inventory.ACMenuRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.carver.ACCarverRegistry;
import com.github.alexmodguy.alexscaves.server.level.feature.ACFeatureRegistry;
import com.github.alexmodguy.alexscaves.server.level.structure.ACStructureRegistry;
import com.github.alexmodguy.alexscaves.server.level.structure.piece.ACStructurePieceRegistry;
import com.github.alexmodguy.alexscaves.server.level.structure.processor.ACStructureProcessorRegistry;
import com.github.alexmodguy.alexscaves.server.level.surface.ACSurfaceRuleConditionRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACAdvancementTriggerRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACCreativeTabRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACDataComponentRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACLootTableRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACPotPatternRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACVanillaMapUtil;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.recipe.ACRecipeRegistry;

/**
 * Fabric content registration. On Fabric, AC's loader-agnostic {@code RegistrationProvider}
 * (FabricRegistrationProvider) registers each entry EAGERLY when {@code DEF_REG.register(...)} runs — which
 * happens as each registry class's static fields initialise. So merely forcing class-init of every registry class
 * (by touching its {@code DEF_REG}) registers all of AC's content. This mirrors what NeoForge does implicitly via
 * {@code NeoForgeRegistration.finishRegistration(bus, DEF_REG...)}. Order matches NeoForge's (blocks before
 * block-entities/items, etc.) so dependent entries resolve.
 */
public final class FabricContentRegistration {

    private FabricContentRegistration() {
    }

    public static void registerAll() {
        touch(
                ACBlockRegistry.DEF_REG, ACBlockEntityRegistry.DEF_REG, ACItemRegistry.DEF_REG,
                ACParticleRegistry.DEF_REG, ACEntityRegistry.DEF_REG, ACPOIRegistry.DEF_REG,
                ACFeatureRegistry.DEF_REG, ACSurfaceRuleConditionRegistry.DEF_REG, ACCarverRegistry.DEF_REG,
                ACSoundRegistry.DEF_REG, ACStructureRegistry.DEF_REG, ACStructurePieceRegistry.DEF_REG,
                ACStructureProcessorRegistry.DEF_REG, ACEffectRegistry.DEF_REG, ACEffectRegistry.POTION_DEF_REG,
                ACMenuRegistry.DEF_REG, ACRecipeRegistry.DEF_REG, ACRecipeRegistry.TYPE_DEF_REG,
                ACAdvancementTriggerRegistry.DEF_REG, ACCreativeTabRegistry.DEF_REG,
                ACDataComponentRegistry.DEF_REG, ACLootTableRegistry.LOOT_FUNCTION_DEF_REG,
                ACVanillaMapUtil.DEF_REG);
        // Registries whose entries are populated by an explicit init() rather than only static-field registration.
        ACEntityDataRegistry.init();
        ACDataComponentRegistry.init();
        ACPotPatternRegistry.init();
        ACBiomeRegistry.init();
        // Fluids must exist + their ACFluidRegistry suppliers be assigned BEFORE the block/item flush constructs the
        // fluid blocks (LiquidBlock ctor dereferences the fluid) and buckets.
        com.github.alexmodguy.alexscaves.fabric.fluid.FabricFluids.register();
        // All registry classes are now loaded and every registration recorded — run them in provider-creation order
        // (blocks before block-entities/items, ...) so cross-registry supplier references resolve.
        FabricRegistrationFactory.flushAll();
    }

    /** No-op sink; evaluating each argument forces its declaring registry class to initialise (and thus register). */
    private static void touch(Object... registries) {
    }
}
