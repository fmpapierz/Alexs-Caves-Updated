package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fabric entity physics for AC's fluids, part 2 of 2 (see {@code EntityACFluidsMixin} for the tracker setup).
 *
 * <p>Acid and purple soda behave as water for a living entity's movement decisions, wrapped at the exact water
 * checks so the vanilla water code paths run unchanged:
 * <ul>
 *   <li>{@code shouldTravelInFluid}/{@code travelInFluid}: swim with vanilla water physics — slowdown, gravity
 *       float, climb-out — the same behavior NeoForge gets for purple soda by default (FluidType.move returning
 *       false falls back to water movement) and effectively for acid ({@code AcidFluidType#move} is a copy of
 *       the water swim math).</li>
 *   <li>{@code baseTick}'s eye-in-water check: drowning, air refill and underwater vehicle dismount apply while
 *       submerged (NeoForge: {@code FluidType#canDrownIn}, default true for both fluids).</li>
 *   <li>{@code aiStep}'s jump handling: holding jump swims upward instead of hopping on the floor. The wrapped
 *       {@code getFluidHeight} discriminates on the tag argument so the lava branch is untouched.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityACFluidsMixin {

    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"), require = 1)
    private boolean alexscaves$drownInACFluids(LivingEntity instance, TagKey<Fluid> tag, Operation<Boolean> original) {
        boolean eyeIn = original.call(instance, tag);
        if (!eyeIn && tag == FluidTags.WATER) {
            eyeIn = ACFluidRegistry.isEntityEyeInACFluid(instance);
        }
        return eyeIn;
    }

    @WrapOperation(method = "shouldTravelInFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"), require = 1)
    private boolean alexscaves$travelInACFluids(LivingEntity instance, Operation<Boolean> original) {
        return original.call(instance) || ACFluidRegistry.isEntityInACFluid(instance);
    }

    @WrapOperation(method = "travelInFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"), require = 1)
    private boolean alexscaves$swimACFluidsLikeWater(LivingEntity instance, Operation<Boolean> original) {
        return original.call(instance) || ACFluidRegistry.isEntityInACFluid(instance);
    }

    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getFluidHeight(Lnet/minecraft/tags/TagKey;)D"), require = 2)
    private double alexscaves$jumpFluidHeight(LivingEntity instance, TagKey<Fluid> tag, Operation<Double> original) {
        double height = original.call(instance, tag);
        if (tag == FluidTags.WATER) {
            height = Math.max(height, ACFluidRegistry.entityACFluidHeight(instance));
        }
        return height;
    }

    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"), require = 1)
    private boolean alexscaves$jumpSwimInACFluids(LivingEntity instance, Operation<Boolean> original) {
        return original.call(instance) || ACFluidRegistry.isEntityInACFluid(instance);
    }
}
