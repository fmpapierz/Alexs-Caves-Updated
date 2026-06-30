package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.MeltedCaramelEntity;
import com.github.alexmodguy.alexscaves.server.entity.item.SugarStaffHexEntity;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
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
        super.submit(state, poseStack, submitNodeCollector, camera);
        // TODO(26.2-render): draw the stacked, rotating, fading hex quads (renderHex helper below) using
        //   ACRenderTypes.getPurpleWitch / getVoidBeingCloud. Original logic read entity.getDespawnTime(pt),
        //   getYRenderOffset(), getHexScale(), getId(), tickCount to drive rotation/scale/alpha. These need a
        //   custom SugarStaffHex render state and re-submission through the SubmitNodeCollector pipeline.
    }

    public static void renderHex(PoseStack poseStack, MultiBufferSource multiBufferSource, RenderType renderType, float alpha, float r, float g, float b){
        PoseStack.Pose posestack$pose = poseStack.last();
        Matrix4f matrix4f = posestack$pose.pose();
        Matrix3f matrix3f = posestack$pose.normal();
        VertexConsumer vertexconsumer = multiBufferSource.getBuffer(renderType);
        vertex(vertexconsumer, matrix4f, matrix3f, 240, 0.0F, 0, 0, 1, alpha, r, g, b);
        vertex(vertexconsumer, matrix4f, matrix3f, 240, 1.0F, 0, 1, 1, alpha, r, g, b);
        vertex(vertexconsumer, matrix4f, matrix3f, 240, 1.0F, 1, 1, 0, alpha, r, g, b);
        vertex(vertexconsumer, matrix4f, matrix3f, 240, 0.0F, 1, 0, 0, alpha, r, g, b);
    }

    private static void vertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, Matrix3f matrix3f, int p_253829_, float x, int y, int u, int v, float alpha, float r, float g, float b) {
        vertexConsumer.addVertex(matrix4f, x - 0.5F, (float) 0.01F, y - 0.5F).setColor(r, g, b, alpha).setUv((float) u, (float) v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(p_253829_).setNormal(0.0F, 1.0F, 0.0F);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
