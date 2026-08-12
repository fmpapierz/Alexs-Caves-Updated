package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.GumballEntity;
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
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class GumballRenderer extends EntityRenderer<GumballEntity, EntityRenderState> {
    private static final Identifier TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_0.png");
    private static final Identifier TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_1.png");
    private static final Identifier TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_2.png");
    private static final Identifier TEXTURE_3 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_3.png");
    private static final Identifier TEXTURE_4 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_4.png");
    private static final Identifier TEXTURE_5 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_5.png");
    private static final Identifier TEXTURE_6 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_6.png");
    private static final Identifier TEXTURE_7 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_7.png");
    private static final Identifier TEXTURE_8 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_8.png");
    private static final Identifier TEXTURE_9 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_9.png");
    private static final Identifier TEXTURE_10 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_10.png");
    private static final Identifier TEXTURE_EXPLODING = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_exploding.png");

    public GumballRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        GumballEntity entity = ACEntityRenderHelper.source(state, GumballEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        // Packed light from the render state (replaces the old packedLight render() parameter).
        final int packedLight = state.lightCoords;

        poseStack.pushPose();
        float explodeAmount = entity.getExplodeProgress(partialTicks);
        float scale = entity.isExplosive() ? 0.5F + explodeAmount * 0.2F : 0.25F;
        poseStack.scale(scale, scale, scale);
        // 26.2: this.entityRenderDispatcher.cameraOrientation() -> CameraRenderState.orientation (camera-facing billboard).
        poseStack.mulPose(camera.orientation);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));

        final Identifier texture = getTextureLocation(entity);
        // Base color quad (was RenderType.entityCutoutNoCull -> RenderTypes.entityCutout; no NoCull variant in 26.2).
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            Matrix3f matrix3f = pose.normal();
            vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 0.0F, 0, 0, 1, 1F);
            vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 1.0F, 0, 1, 1, 1F);
            vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 1.0F, 1, 1, 0, 1F);
            vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 0.0F, 1, 0, 0, 1F);
        });

        if (entity.isExplosive()) {
            final float explodeColorChange = entity.getBounces() >= entity.getMaximumBounces()
                    ? 1.0F - 0.5F * (1F + Mth.sin((entity.tickCount + partialTicks) * 0.9F))
                    : 0.0F;
            // Emissive pulse overlay (RenderType.entityTranslucentEmissive -> RenderTypes.entityTranslucentEmissive).
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE_EXPLODING), (pose, vertexConsumer) -> {
                Matrix4f matrix4f = pose.pose();
                Matrix3f matrix3f = pose.normal();
                vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 0.0F, 0, 0, 1, explodeColorChange);
                vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 1.0F, 0, 1, 1, explodeColorChange);
                vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 1.0F, 1, 1, 0, explodeColorChange);
                vertex(vertexConsumer, matrix4f, matrix3f, packedLight, 0.0F, 1, 0, 0, explodeColorChange);
            });
        }
        poseStack.popPose();
        // NOTE: original called super.render() for the shadow/nameplate; the 26.2 base submit runs separately.
    }

    private static void vertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, Matrix3f matrix3f, int p_253829_, float x, int y, int u, int v, float alpha) {
        Vector3f vector3f = new Vector3f(0.0F, 1.0F, 0.0F);
        vector3f.mul(matrix3f);
        vertexConsumer.addVertex(matrix4f, x - 0.5F, (float)y - 0.25F, 0.0F).setColor(1F, 1F, 1F, alpha).setUv((float)u, (float)v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(p_253829_).setNormal(vector3f.x, vector3f.y, vector3f.z);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        // Render state carries no color; texture is resolved from the source entity in submit().
        return TEXTURE_0;
    }

    private Identifier getTextureLocation(GumballEntity gumballEntity) {
        switch (gumballEntity.getColor()) {
            case 0:
                return TEXTURE_0;
            case 1:
                return TEXTURE_1;
            case 2:
                return TEXTURE_2;
            case 3:
                return TEXTURE_3;
            case 4:
                return TEXTURE_4;
            case 5:
                return TEXTURE_5;
            case 6:
                return TEXTURE_6;
            case 7:
                return TEXTURE_7;
            case 8:
                return TEXTURE_8;
            case 9:
                return TEXTURE_9;
            case 10:
                return TEXTURE_10;
            default:
                return TEXTURE_0;
        }
    }
}
