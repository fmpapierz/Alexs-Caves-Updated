package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stores the source entity on every {@code LivingEntityRenderState} (runs for all living-entity
 * renderers via their {@code super.extractRenderState} call), so Citadel models can bridge their
 * {@code setupAnim(entity, …)} animation without per-renderer changes.
 */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererExtractMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void ac_storeSourceEntity(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((ACRenderStateSource) state).ac_setSourceEntity(entity);
        // Captured here too so the setupRotations hook can use the same partial tick vanilla extracted with,
        // rather than re-sampling the delta tracker mid-frame.
        ((ACRenderStateSource) state).ac_setSourcePartialTick(partialTick);
    }
}
