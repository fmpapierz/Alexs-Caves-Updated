package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GumWormSegmentModel;
import com.github.alexmodguy.alexscaves.server.entity.living.GumWormSegmentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class GumWormSegmentRenderer extends EntityRenderer<GumWormSegmentEntity, EntityRenderState> {

    private static final Identifier TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gum_worm_segment_0.png");
    private static final Identifier TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gum_worm_segment_1.png");
    private static final Identifier TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gum_worm_segment_2.png");
    private static final Identifier TEXTURE_CONNECTOR = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gum_worm_connection.png");
    private static final GumWormSegmentModel MODEL = new GumWormSegmentModel();

    public GumWormSegmentRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    public boolean shouldRender(GumWormSegmentEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity nextWorm = entity.getFrontEntity();
            if (nextWorm != null) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = nextWorm.position();
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));
            }
            return false;
        }
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): old render() drew the segment model oriented to yaw/pitch (entityCutoutNoCull) and, when attached,
        // a gum connector quad (renderGum) toward the front entity. Reimplement under the submit pipeline with a custom render
        // state carrying yaw/pitch, front/back attachment flags and the connector target. renderGum helper retained below.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public static void renderGum(Vec3 to, PoseStack poseStack, VertexConsumer gumConsumer, int packedLightIn, int overlayCoords) {
        double d = to.horizontalDistance();
        float rotY = (float) (Mth.atan2(to.x, to.z) * (double) (180F / (float) Math.PI));
        float rotX = (float) (-(Mth.atan2(to.y, d) * (double) (180F / (float) Math.PI))) - 90.0F;
        float length = (float) to.length();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        poseStack.mulPose(Axis.XP.rotationDegrees(rotX));
        poseStack.translate(0, -length, 0);
        PoseStack.Pose posestack$pose = poseStack.last();
        Matrix4f matrix4f = posestack$pose.pose();
        gumConsumer.addVertex(matrix4f, 0, 0, -0.5F).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        gumConsumer.addVertex(matrix4f, 0, 0, 0.5F).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        gumConsumer.addVertex(matrix4f, 0, length, 0.5F).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        gumConsumer.addVertex(matrix4f, 0, length, -0.5F).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        poseStack.popPose();
    }

    public static int getOverlayCoords(GumWormSegmentEntity segmentEntity, float f) {
        return OverlayTexture.pack(OverlayTexture.u(f), OverlayTexture.v(segmentEntity.renderHurtFlag));
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        // TODO(26.2-render): pick TEXTURE_0/1/2 from segment index (entity.getIndex() % 3) via a custom render state
        return TEXTURE_0;
    }
}
