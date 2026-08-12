package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WaterBoltModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.WaterBoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class WaterBoltRenderer extends EntityRenderer<WaterBoltEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/water_bolt.png");
    private static final Identifier OVERLAY_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/water_bolt_overlay.png");
    private static final WaterBoltModel MODEL = new WaterBoltModel();
    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/trail.png");

    public WaterBoltRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        WaterBoltEntity entity = ACEntityRenderHelper.source(state, WaterBoltEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();

        int waterColorAt = entity.level().getBiome(entity.blockPosition()).value().getWaterColor();
        float colorR = (waterColorAt >> 16 & 255) / 255F;
        float colorG = (waterColorAt >> 8 & 255) / 255F;
        float colorB = (waterColorAt & 255) / 255F;

        // ---- bolt body + overlay model (ported verbatim from the 1.21.1 render()) ----
        poseStack.pushPose();
        poseStack.translate(0.0D, (double) 0.25F, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
        // MODEL is a shared static and submitCustomGeometry defers the draw, so the pose is re-applied inside
        // each draw; posing here would make every bolt in view render with the last one's pose.
        Runnable poseModel = () -> MODEL.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F);
        // ACRenderTypes.getBubbledNoCull still exists in 26.2 and returns a RenderType;
        // ColorUtil.packColor(r,g,b,1) -> ARGB.colorFromFloat(a,r,g,b) with alpha first; -1 = white opaque.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getBubbledNoCull(TEXTURE), MODEL,
                240, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1.0F, colorR, colorG, colorB), poseModel);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getBubbledNoCull(OVERLAY_TEXTURE), MODEL,
                240, OverlayTexture.NO_OVERLAY, -1, poseModel);
        poseStack.popPose();

        // ---- trail quads (ported: entity.getTrailPosition / hasTrail, manual VertexConsumer geometry) ----
        if (entity.hasTrail()) {
            double x = Mth.lerp(partialTicks, entity.xOld, entity.getX());
            double y = Mth.lerp(partialTicks, entity.yOld, entity.getY());
            double z = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
            poseStack.pushPose();
            poseStack.translate(-x, -y, -z);
            renderTrail(entity, partialTicks, poseStack, submitNodeCollector, colorR, colorG, colorB, 0.6F, 240);
            poseStack.popPose();
        }
    }

    private void renderTrail(WaterBoltEntity entityIn, float partialTicks, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float trailR, float trailG, float trailB, float trailA, int packedLightIn) {
        float trailHeight = 0.5F;
        float trailZRot = 0;
        Vec3 topAngleVec = new Vec3(0, trailHeight, 0).zRot(trailZRot);
        Vec3 bottomAngleVec = new Vec3(0, -trailHeight, 0).zRot(trailZRot);
        // Snapshot the current pose; the geometry callback runs later inside the submit pipeline.
        Matrix4f matrix4f = new Matrix4f(poseStack.last().pose());
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getBubbledNoCull(TRAIL_TEXTURE), (pose, vertexconsumer) -> {
            int samples = 0;
            int sampleSize = 10;
            Vec3 drawFrom = entityIn.getTrailPosition(0, partialTicks);
            while (samples < sampleSize) {
                Vec3 sample = entityIn.getTrailPosition(samples + 2, partialTicks);
                float u1 = samples / (float) sampleSize;
                float u2 = u1 + 1 / (float) sampleSize;

                Vec3 draw1 = drawFrom;
                Vec3 draw2 = sample;

                vertexconsumer.addVertex(matrix4f, (float) draw1.x + (float) bottomAngleVec.x, (float) draw1.y + (float) bottomAngleVec.y, (float) draw1.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 1F).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw2.x + (float) bottomAngleVec.x, (float) draw2.y + (float) bottomAngleVec.y, (float) draw2.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 1F).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw2.x + (float) topAngleVec.x, (float) draw2.y + (float) topAngleVec.y, (float) draw2.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 0).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw1.x + (float) topAngleVec.x, (float) draw1.y + (float) topAngleVec.y, (float) draw1.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 0).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                samples++;
                drawFrom = sample;
            }
        });
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
