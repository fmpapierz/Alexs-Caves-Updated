package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHandlers;
import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AC-native replacement for Citadel's {@code EventLivingRenderer.SetupRotations} — the magnetic-entity body
 * rotation. Fires at the return of vanilla rotation setup (pose stack already rotated), so AC's rotation
 * composes on top of vanilla's.
 *
 * <p>26.2 hands {@code setupRotations} a render state rather than the live entity. AC reads the entity and
 * partial tick straight off the state via {@link ACRenderStateSource} (populated by
 * {@link LivingEntityRendererExtractMixin}), so no extract-to-submit bridging map is needed.
 *
 * <p>Note this only fires when the base implementation runs: a renderer that overrides
 * {@code setupRotations} without calling super does not get AC's rotation. That matches the old
 * Citadel-dispatched behaviour.
 */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererSetupRotationsMixin {

    // Erasure of M is EntityModel; the shadow must be declared raw to match.
    @Shadow
    protected EntityModel model;

    @Inject(method = "setupRotations", at = @At("RETURN"))
    private void ac_setupEntityRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot,
                                         float entityScale, CallbackInfo ci) {
        ACRenderStateSource source = (ACRenderStateSource) state;
        LivingEntity entity = source.ac_getSourceEntity();
        if (entity == null) {
            return;
        }
        ACClientEventHandlers.setupEntityRotations(entity, this.model, poseStack, bodyRot,
                source.ac_getSourcePartialTick());
    }
}
