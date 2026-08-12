package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.entity.LivingEntityRendererAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 26.2 moved {@code scale} from {@code scale(LivingEntity, PoseStack, float)} to
 * {@code scale(S state, PoseStack)}; it is still protected, so the Notor hologram reaches it through here.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<S extends LivingEntityRenderState> implements LivingEntityRendererAccessor {

    @Shadow
    protected abstract void scale(S state, PoseStack poseStack);

    @SuppressWarnings("unchecked")
    @Override
    public void ac_scaleForHologram(LivingEntityRenderState state, PoseStack poseStack) {
        this.scale((S) state, poseStack);
    }
}
