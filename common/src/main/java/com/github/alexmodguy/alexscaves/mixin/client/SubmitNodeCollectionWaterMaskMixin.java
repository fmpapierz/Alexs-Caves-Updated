package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts the submarine's water mask in the render phase 26.2 reserves for water masks.
 *
 * <p>26.2 has a dedicated {@code waterMask} phase, and {@code FeatureRenderDispatcher.executeTranslucent} runs it
 * as the very last thing before {@code LevelRenderer} draws the translucent chunk layer -- i.e. after every
 * translucent feature, immediately before the water. Vanilla reaches it from {@code submitModel} and only on an
 * identity check against {@code RenderTypes.waterMask()}; {@code submitCustomGeometry} has no such branch and
 * sorts purely on {@code RenderType.hasBlending()}, so AC's mask landed in {@code translucentCustomGeometry}
 * instead -- the FIRST group of the translucent pass.</p>
 *
 * <p>That is wrong twice over. It writes cabin-box depth before {@code translucentBlocksAndItems},
 * {@code breakingOverlay}, {@code shapeOutlines}, {@code gizmos} and the entity outline pass, clipping all of
 * them inside the hull; and, worse, it shares a phase with the submarine's own translucent draws (damage
 * overlay, buttons, glow eyes, floodlight cone), where {@code SimpleFeatureRenderPhase} batches by render type
 * into a {@code HashMap} and replays it in bucket order. Whether the depth-only mask ran before or after the
 * draws it would clip was therefore unspecified.</p>
 *
 * <p>AC cannot simply switch to {@code RenderTypes.waterMask()} and get the identity check for free: vanilla's
 * water-mask pipeline culls back faces, and the submarine's mask is a box the camera sits INSIDE in first
 * person -- the one case the mask exists for. Culled, every face facing the player is dropped and the mask
 * writes nothing at all. AC's pipeline is vanilla's with culling off for exactly that reason, so the render
 * type has to stay AC's and the routing has to happen here.</p>
 */
@Mixin(SubmitNodeCollection.class)
public abstract class SubmitNodeCollectionWaterMaskMixin {

    @Shadow
    @Final
    public SimpleFeatureRenderPhase waterMask;

    @Inject(method = "submitCustomGeometry", at = @At("HEAD"), cancellable = true, require = 1)
    private void ac_submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer customGeometryRenderer, CallbackInfo ci) {
        if (renderType == ACRenderTypes.getSubmarineMask()) {
            // Same submit vanilla would have built; only the phase it goes into differs.
            this.waterMask.submit(new CustomFeatureRenderer.Submit(poseStack.last().copy(), renderType, customGeometryRenderer));
            ci.cancel();
        }
    }
}
