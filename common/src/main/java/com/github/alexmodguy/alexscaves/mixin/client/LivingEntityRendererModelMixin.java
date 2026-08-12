package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 26.2 render bring-up: Citadel-derived models ({@link BasicEntityModel}) keep their geometry in custom
 * {@code AdvancedModelBox}es and pass an empty {@code root} ModelPart to the (now final) vanilla
 * {@code renderToBuffer}, so the standard {@code submitModel} path draws nothing and AC entities are
 * invisible. This redirect intercepts the model submission in {@code LivingEntityRenderer.submit} and,
 * for Citadel models, submits the boxes via {@code submitCustomGeometry} instead. Vanilla models are
 * submitted unchanged.
 */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererModelMixin {

    @Redirect(
            method = "submit",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void ac_submitCitadelModel(SubmitNodeCollector collector, Model model, Object state, PoseStack poseStack,
                                       RenderType renderType, int light, int overlay, int color,
                                       TextureAtlasSprite sprite, int outlineColor,
                                       ModelFeatureRenderer.CrumblingOverlay crumbling) {
        if (model instanceof BasicEntityModel<?> citadelModel) {
            // Posed HERE so that anything reading the model between now and the draw — every RenderLayer, and
            // renderers that sample a bone position — sees this entity's pose, exactly as vanilla does.
            ((EntityModel<EntityRenderState>) model).setupAnim((EntityRenderState) state);
            collector.submitCustomGeometry(poseStack, renderType, (pose, vertexConsumer) -> {
                // And posed AGAIN here, because submitCustomGeometry DEFERS: the model is a single shared
                // instance, so by draw time the field values above belong to whichever entity was submitted
                // last. Without this, two of the same mob in view both render with the last one's pose and
                // its per-entity model state — a baby and an adult both came out baby-sized.
                ((EntityModel<EntityRenderState>) model).setupAnim((EntityRenderState) state);
                PoseStack legacy = new PoseStack();
                // set(Pose) carries the normal matrix and trustedNormals across too; copying only the pose
                // matrix left every Citadel model lit through an identity normal matrix (no yaw response).
                legacy.last().set(pose);
                citadelModel.render(legacy, vertexConsumer, light, overlay, color);
            });
        } else {
            collector.submitModel(model, state, poseStack, renderType, light, overlay, color, sprite, outlineColor, crumbling);
        }
    }
}
