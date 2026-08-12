package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.MeltedCaramelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public class MeltedCaramelRenderer extends EntityRenderer<MeltedCaramelEntity, EntityRenderState> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/melted_caramel.png");

    public MeltedCaramelRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        MeltedCaramelEntity entity = ACEntityRenderHelper.source(state, MeltedCaramelEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        poseStack.pushPose();
        float despawnsIn = entity.getDespawnTime(partialTicks);
        float randomRotation = entity.getId() % 4 * 90;
        float randomYOffset = entity.getYRenderOffset();
        float alpha = Math.min(20F, despawnsIn) / 20F;
        poseStack.translate(0, randomYOffset, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(randomRotation));
        // Original built a single translucent ground quad from four vertices via a MultiBufferSource
        // buffer; in 26.2 that draw is re-authored as one custom-geometry submission (the render type is
        // the translucent one the original got its buffer for). state.lightCoords replaces the removed
        // per-render packedLight argument.
        final int light = state.lightCoords;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE), (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            vertex(vertexConsumer, matrix4f, light, 0.0F, 0, 0, 1, alpha);
            vertex(vertexConsumer, matrix4f, light, 1.0F, 0, 1, 1, alpha);
            vertex(vertexConsumer, matrix4f, light, 1.0F, 1, 1, 0, alpha);
            vertex(vertexConsumer, matrix4f, light, 0.0F, 1, 0, 0, alpha);
        });
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, int light, float x, int y, int u, int v, float alpha) {
        vertexConsumer.addVertex(matrix4f, x - 0.5F, 0.01F, y - 0.5F).setColor(1F, 1F, 1F, alpha).setUv((float) u, (float) v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
