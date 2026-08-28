package com.github.alexmodguy.alexscaves.server.block.fluid;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import java.util.function.Supplier;

/**
 * Loader-agnostic fluid handles + identity checks. The actual fluids are created and registered per loader
 * (NeoForge: BaseFlowingFluid + FluidType in NeoForgeFluids; Fabric: FlowableFluid) which then assigns these
 * suppliers. Content compares fluids via {@link #isAcid}/{@link #isPurpleSoda} instead of NeoForge's
 * {@code FluidState#getFluidType()} (no vanilla/Fabric analogue).
 *
 * <p>The {@code c:acid}/{@code c:soda} tags (shipped in common data, containing exactly AC's four fluids) key
 * the Fabric entity physics: 26.2's {@code EntityFluidInteraction} tracks fluids per {@code TagKey}, so
 * Fabric's mixins register these two tags as extra trackers and the entity helpers below read the tracked
 * heights back. NeoForge does not use them — its FluidType system covers entity physics natively.
 */
public class ACFluidRegistry {

    public static final TagKey<Fluid> ACID_TAG = TagKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath("c", "acid"));
    public static final TagKey<Fluid> PURPLE_SODA_TAG = TagKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath("c", "soda"));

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

    public static boolean isACFluid(FluidState state) {
        return isAcid(state) || isPurpleSoda(state);
    }

    /** Whether the entity's fluid tracker has it touching acid or purple soda (analogous to {@code isInWater}). */
    public static boolean isEntityInACFluid(Entity entity) {
        return entity.getFluidHeight(ACID_TAG) > 0.0D || entity.getFluidHeight(PURPLE_SODA_TAG) > 0.0D;
    }

    /** Whether the entity's eyes are submerged in acid or purple soda (analogous to {@code isEyeInFluid(WATER)}). */
    public static boolean isEntityEyeInACFluid(Entity entity) {
        return entity.isEyeInFluid(ACID_TAG) || entity.isEyeInFluid(PURPLE_SODA_TAG);
    }

    /** The larger of the entity's tracked acid/soda fluid heights above its feet. */
    public static double entityACFluidHeight(Entity entity) {
        return Math.max(entity.getFluidHeight(ACID_TAG), entity.getFluidHeight(PURPLE_SODA_TAG));
    }
}
