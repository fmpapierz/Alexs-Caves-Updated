package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

/**
 * Fabric entity physics for AC's fluids, part 1 of 2 (see {@code LivingEntityACFluidsMixin}).
 *
 * <p>26.2 tracks an entity's fluid contact per {@code TagKey<Fluid>} in {@code EntityFluidInteraction},
 * constructed with only WATER and LAVA. NeoForge replaces that system with per-FluidType tracking, which is how
 * acid/purple soda get swim physics there; Fabric has no fluid API, so this mixin extends the vanilla tracker
 * with the {@code c:acid}/{@code c:soda} tags and adds the entity-level side effects the tracker feeds
 * (fall-damage reset and flowing-fluid push — 0.014 is water's motion scale, which is also NeoForge's FluidType
 * default for both AC fluids). The swim-pose checks below make sprint-swimming work in the two fluids, matching
 * NeoForge's {@code FluidType#canSwim} default of true.
 */
@Mixin(Entity.class)
public abstract class EntityACFluidsMixin {

    @Shadow
    @Final
    private EntityFluidInteraction fluidInteraction;

    @Shadow
    public abstract boolean isPushedByFluid();

    @Shadow
    public abstract void resetFallDistance();

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityFluidInteraction;<init>(Ljava/util/Set;)V"), require = 1)
    private static Set<TagKey<Fluid>> alexscaves$trackACFluids(Set<TagKey<Fluid>> fluids) {
        Set<TagKey<Fluid>> tracked = new HashSet<>(fluids);
        tracked.add(ACFluidRegistry.ACID_TAG);
        tracked.add(ACFluidRegistry.PURPLE_SODA_TAG);
        return tracked;
    }

    @Inject(method = "updateFluidInteraction", at = @At("RETURN"), require = 1)
    private void alexscaves$acFluidPushAndFall(CallbackInfoReturnable<Boolean> cir) {
        boolean inAcid = this.fluidInteraction.isInFluid(ACFluidRegistry.ACID_TAG);
        boolean inSoda = this.fluidInteraction.isInFluid(ACFluidRegistry.PURPLE_SODA_TAG);
        if (!inAcid && !inSoda) {
            return;
        }
        this.resetFallDistance();
        if (this.isPushedByFluid()) {
            Entity self = (Entity) (Object) this;
            if (inAcid) {
                this.fluidInteraction.applyCurrentTo(ACFluidRegistry.ACID_TAG, self, 0.014D);
            }
            if (inSoda) {
                this.fluidInteraction.applyCurrentTo(ACFluidRegistry.PURPLE_SODA_TAG, self, 0.014D);
            }
        }
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;isInWater()Z"), require = 1)
    private boolean alexscaves$keepSwimPoseInACFluid(Entity instance, Operation<Boolean> original) {
        return original.call(instance) || ACFluidRegistry.isEntityInACFluid(instance);
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;isUnderWater()Z"), require = 1)
    private boolean alexscaves$startSwimPoseUnderACFluid(Entity instance, Operation<Boolean> original) {
        return original.call(instance)
                || (ACFluidRegistry.isEntityEyeInACFluid(instance) && ACFluidRegistry.isEntityInACFluid(instance));
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"), require = 1)
    private boolean alexscaves$swimPoseFluidStateCheck(FluidState instance, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(instance, tag) || ACFluidRegistry.isACFluid(instance);
    }
}
