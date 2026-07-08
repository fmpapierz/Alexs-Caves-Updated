package com.github.alexmodguy.alexscaves.server.block.fluid;

import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import java.util.function.Supplier;

/**
 * Loader-agnostic fluid handles + identity checks. The actual fluids are created and registered per loader
 * (NeoForge: BaseFlowingFluid + FluidType in NeoForgeFluids; Fabric: FlowableFluid) which then assigns these
 * suppliers. Content compares fluids via {@link #isAcid}/{@link #isPurpleSoda} instead of NeoForge's
 * {@code FluidState#getFluidType()} (no vanilla/Fabric analogue).
 */
public class ACFluidRegistry {

    public static Supplier<FlowingFluid> ACID_FLUID_SOURCE = () -> null;
    public static Supplier<FlowingFluid> ACID_FLUID_FLOWING = () -> null;
    public static Supplier<FlowingFluid> PURPLE_SODA_FLUID_SOURCE = () -> null;
    public static Supplier<FlowingFluid> PURPLE_SODA_FLUID_FLOWING = () -> null;

    public static boolean isAcid(Fluid fluid) {
        return fluid == ACID_FLUID_SOURCE.get() || fluid == ACID_FLUID_FLOWING.get();
    }

    public static boolean isAcid(FluidState state) {
        return isAcid(state.getType());
    }

    public static boolean isPurpleSoda(Fluid fluid) {
        return fluid == PURPLE_SODA_FLUID_SOURCE.get() || fluid == PURPLE_SODA_FLUID_FLOWING.get();
    }

    public static boolean isPurpleSoda(FluidState state) {
        return isPurpleSoda(state.getType());
    }
}
