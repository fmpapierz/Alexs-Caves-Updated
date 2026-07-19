package com.github.alexmodguy.alexscaves.fabric.fluid;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Registers AC's fluids on Fabric (into {@code BuiltInRegistries.FLUID}) and wires the common {@link ACFluidRegistry}
 * suppliers. Must run BEFORE the block/item flush, because AC's fluid blocks (LiquidBlock) and buckets dereference
 * these fluids in their constructors.
 */
public final class FabricFluids {

    private FabricFluids() {
    }

    public static void register() {
        FlowingFluid acidSource = register("acid", new AcidFluid.Source());
        FlowingFluid acidFlowing = register("acid_flowing", new AcidFluid.Flowing());
        FlowingFluid sodaSource = register("purple_soda", new PurpleSodaFluid.Source());
        FlowingFluid sodaFlowing = register("purple_soda_flowing", new PurpleSodaFluid.Flowing());
        ACFluidRegistry.ACID_FLUID_SOURCE = () -> acidSource;
        ACFluidRegistry.ACID_FLUID_FLOWING = () -> acidFlowing;
        ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE = () -> sodaSource;
        ACFluidRegistry.PURPLE_SODA_FLUID_FLOWING = () -> sodaFlowing;
    }

    private static <T extends FlowingFluid> T register(String name, T fluid) {
        return Registry.register(BuiltInRegistries.FLUID, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name), fluid);
    }
}
