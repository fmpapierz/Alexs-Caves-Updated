package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource;
import com.github.alexmodguy.alexscaves.server.entity.util.HeadRotationEntityAccessor;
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
 *
 * <p>It also brackets the extraction with the magnetic head rotation, which the 1.21.1
 * {@code RenderLivingEvent.Pre}/{@code Post} pair used to bracket the whole render with. It has to move here:
 * {@code extractRenderState} is what resolves {@code yHeadRotO}/{@code yHeadRot}/{@code getXRot} into
 * {@code state.bodyRot}, {@code state.yRot} and {@code state.xRot}, and nothing downstream reads the entity
 * again, so turning the entity any later would change nothing the model sees. A mob attached to a ceiling or
 * a wall therefore looks along its attachment face instead of along its raw yaw.</p>
 */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererExtractMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"), require = 1)
    private void ac_setMagnetHeadRotation(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        // Unconditional, as the 1.21.1 handler was: the duck is implemented by :common's LivingEntityMixin for
        // every LivingEntity, and MagnetUtil#rotateHead is a no-op for anything not attached to a magnet.
        ((HeadRotationEntityAccessor) entity).setMagnetHeadRotation();
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"), require = 1)
    private void ac_resetMagnetHeadRotation(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((HeadRotationEntityAccessor) entity).resetMagnetHeadRotation();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 1)
    private void ac_storeSourceEntity(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((ACRenderStateSource) state).ac_setSourceEntity(entity);
        // Captured here too so the setupRotations hook can use the same partial tick vanilla extracted with,
        // rather than re-sampling the delta tracker mid-frame.
        ((ACRenderStateSource) state).ac_setSourcePartialTick(partialTick);
    }
}
