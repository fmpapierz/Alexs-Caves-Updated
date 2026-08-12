package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.SugarStaffHexEntity;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public class SugarStaffHexRenderer extends EntityRenderer<SugarStaffHexEntity, EntityRenderState> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sugar_staff_hex.png");

    public SugarStaffHexRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        PostEffectRegistry.renderEffectForNextTick(ClientProxy.PURPLE_WITCH_SHADER);
        SugarStaffHexEntity entity = ACEntityRenderHelper.source(state, SugarStaffHexEntity.class);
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
        float tickCount = entity.tickCount + partialTicks;
        float minAge = Math.min(1F, Math.min(tickCount, despawnsIn) / 10F);
        float alpha = minAge;
        float alpha2 = alpha * alpha;
        float scale = 4.0F * entity.getHexScale();
        poseStack.translate(0, randomYOffset, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(randomRotation + 3.0F * tickCount));
        poseStack.scale(scale, scale, scale);
        renderHex(submitNodeCollector, poseStack, ACRenderTypes.getPurpleWitch(TEXTURE), 1F, 1F, 1F - alpha2, 1F);
        for (int i = 0; i < 5; i++) {
            float f = (1F - i / 5F) * 0.5F;
            float bob = (float) (Math.sin(tickCount * 0.2F + i) * 0.005F);
            renderHex(submitNodeCollector, poseStack, ACRenderTypes.getVoidBeingCloud(TEXTURE), 1 * f, 1F, 1F - alpha2 * f, 1F);
            poseStack.translate(0, 0.01F + bob + (1F - alpha2) * 0.03F, 0);
        }
        poseStack.popPose();
    }

    // The hex is a raw 4-corner quad (not a Citadel model). MultiBufferSource was removed in 26.2, so the quad is
    // submitted through the SubmitNodeCollector pipeline as custom geometry. Each call captures the poseStack's
    // current pose, matching the original's incremental translate between draws.
    public static void renderHex(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, RenderType renderType, float alpha, float r, float g, float b) {
        submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            vertex(vertexConsumer, matrix4f, 240, 0.0F, 0, 0, 1, alpha, r, g, b);
            vertex(vertexConsumer, matrix4f, 240, 1.0F, 0, 1, 1, alpha, r, g, b);
            vertex(vertexConsumer, matrix4f, 240, 1.0F, 1, 1, 0, alpha, r, g, b);
            vertex(vertexConsumer, matrix4f, 240, 0.0F, 1, 0, 0, alpha, r, g, b);
        });
    }

    private static void vertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, int p_253829_, float x, int y, int u, int v, float alpha, float r, float g, float b) {
        vertexConsumer.addVertex(matrix4f, x - 0.5F, (float) 0.01F, y - 0.5F).setColor(r, g, b, alpha).setUv((float) u, (float) v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(p_253829_).setNormal(0.0F, 1.0F, 0.0F);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
