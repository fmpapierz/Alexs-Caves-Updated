package com.github.alexmodguy.alexscaves.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Exposes {@code LivingEntityRenderer#scale}, which is protected, so the Notor's hologram can apply a target
 * renderer's own scaling to the figure it projects. Implemented by {@code LivingEntityRendererMixin}.
 */
public interface LivingEntityRendererAccessor {
    void ac_scaleForHologram(LivingEntityRenderState state, PoseStack poseStack);
}
