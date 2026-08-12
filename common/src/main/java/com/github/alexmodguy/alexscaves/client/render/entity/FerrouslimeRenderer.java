package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.FerrouslimeModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.living.FerrouslimeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class FerrouslimeRenderer extends EntityRenderer<FerrouslimeEntity, EntityRenderState> implements CustomBookEntityRenderer {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/ferrouslime.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/ferrouslime_eyes.png");
    private static final Identifier TEXTURE_GEL = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/ferrouslime_gel.png");
    public static final FerrouslimeModel FERROUSLIME_MODEL = new FerrouslimeModel();
    private boolean sepia = false;

    public FerrouslimeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        FerrouslimeEntity entity = ACEntityRenderHelper.source(state, FerrouslimeEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick(state);
        int light = state.lightCoords;

        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        poseStack.pushPose();
        poseStack.translate(0, 0.2F + entity.getBbHeight() * 0.5F, 0);
        float ageInTicks = entity.tickCount + partialTicks;
        float orbitDist = entity.getSlimeSize(partialTicks) * 0.1F;
        for (int i = 1; i <= entity.getHeadCount(); i++) {
            Vec3 vec3 = entity.getHeadOffsetPos(i);
            if (i > entity.prevHeadCount) {
                vec3 = vec3.scale(entity.getMergeProgress(partialTicks));
            }
            poseStack.pushPose();
            poseStack.translate(vec3.x + orbitDist * Math.sin(i + ageInTicks * 0.05F), vec3.y + orbitDist * Math.sin(2 + i + ageInTicks * 0.1F), vec3.z + orbitDist * Math.cos(i + ageInTicks * 0.035F));
            poseStack.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
            renderHead(entity, partialTicks, poseStack, submitNodeCollector, light);
            poseStack.popPose();
        }
        float gelSize = entity.getSlimeSize(partialTicks) - 0.2F;
        poseStack.pushPose();
        if (sepia || entity.isFakeEntity()) {
            submitGel(submitNodeCollector, poseStack, ACRenderTypes.getBookWidget(TEXTURE_GEL, sepia), entity, gelSize, light);
        } else {
            submitGel(submitNodeCollector, poseStack, ACRenderTypes.getGel(TEXTURE_GEL), entity, gelSize, light);
            submitGelSpikes(submitNodeCollector, poseStack, ACRenderTypes.getGelTriangles(TEXTURE_GEL), entity, partialTicks, gelSize, light);
        }
        poseStack.popPose();
        poseStack.popPose();
    }

    private void renderHead(FerrouslimeEntity entity, float partialTicks, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight) {
        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTicks, entity.yHeadRotO, entity.yHeadRot) - bodyYaw;
        float headPitch = Mth.rotLerp(partialTicks, entity.xRotO, entity.getXRot());
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(180));
        // FERROUSLIME_MODEL is a shared static AND this renderer draws several heads per slime, so the pose has
        // to be re-applied inside every deferred draw — otherwise all heads collapse onto the last one's pose.
        Runnable poseModel = () -> FERROUSLIME_MODEL.setupAnim(entity, 0, 0, entity.tickCount + partialTicks, headYaw, headPitch);
        int overlay = overlayCoords(entity);
        RenderType bodyType = sepia ? ACRenderTypes.getBookWidget(TEXTURE, true) : RenderTypes.entityCutout(TEXTURE);
        RenderType eyesType = sepia ? ACRenderTypes.getBookWidget(TEXTURE_EYES, true) : RenderTypes.eyes(TEXTURE_EYES);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, bodyType, FERROUSLIME_MODEL, packedLight, overlay, -1, poseModel);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, eyesType, FERROUSLIME_MODEL, packedLight, overlay, -1, poseModel);
        poseStack.popPose();
    }

    /** The translucent gel cube around the heads. Raw quads, so it goes straight to submitCustomGeometry. */
    private void submitGel(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, RenderType renderType, FerrouslimeEntity entity, float size, int packedLight) {
        int overlay = overlayCoords(entity);
        int hurtColor = entity.hurtTime > 0 || entity.deathTime > 0 ? 10 : 255;
        float cubeStart = size * -0.5F;
        float cubeEnd = size * 0.5F;
        float textureScale = cubeEnd - cubeStart;
        submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vertexConsumer) -> {
            Matrix4f cubeAt = pose.pose();
            renderCubeFace(vertexConsumer, cubeAt, overlay, hurtColor, packedLight, cubeStart, cubeEnd, cubeStart, cubeEnd, cubeEnd, cubeEnd, cubeEnd, cubeEnd, textureScale);
            renderCubeFace(vertexConsumer, cubeAt, overlay, hurtColor, packedLight, cubeStart, cubeEnd, cubeEnd, cubeStart, cubeStart, cubeStart, cubeStart, cubeStart, textureScale);
            renderCubeFace(vertexConsumer, cubeAt, overlay, hurtColor, packedLight, cubeEnd, cubeEnd, cubeEnd, cubeStart, cubeStart, cubeEnd, cubeEnd, cubeStart, textureScale);
            renderCubeFace(vertexConsumer, cubeAt, overlay, hurtColor, packedLight, cubeStart, cubeStart, cubeStart, cubeEnd, cubeStart, cubeEnd, cubeEnd, cubeStart, textureScale);
            renderCubeFace(vertexConsumer, cubeAt, overlay, hurtColor, packedLight, cubeStart, cubeEnd, cubeStart, cubeStart, cubeStart, cubeStart, cubeEnd, cubeEnd, textureScale);
            renderCubeFace(vertexConsumer, cubeAt, overlay, hurtColor, packedLight, cubeStart, cubeEnd, cubeEnd, cubeEnd, cubeEnd, cubeEnd, cubeStart, cubeStart, textureScale);
        });
    }

    /** The spikes that shoot out of the gel while attacking. Each is one triangle, at its own rotation. */
    private void submitGelSpikes(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, RenderType renderType, FerrouslimeEntity entity, float partialTicks, float size, int packedLight) {
        float length = (size + 1) * entity.getAttackProgress(partialTicks);
        if (length <= 0) {
            return;
        }
        int overlay = overlayCoords(entity);
        int hurtColor = entity.hurtTime > 0 || entity.deathTime > 0 ? 10 : 255;
        float offset = size * 0.25F;
        float width = size * 0.25F;
        for (int i = 0; i < 8; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 45));
            poseStack.mulPose(Axis.XP.rotationDegrees(20 * (float) Math.sin(i * 2.3F + (entity.tickCount + partialTicks) * 0.4F)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(20 * (float) Math.sin(i * 2.3F + (entity.tickCount + partialTicks) * 0.4F)));
            submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vertexConsumer) -> {
                Matrix4f cubeAt = pose.pose();
                vertexConsumer.addVertex(cubeAt, 0, 0, offset + length).setColor(255, hurtColor, hurtColor, 255).setUv(0, 0).setOverlay(overlay).setLight(packedLight).setNormal(0.0F, -1.0F, 0.0F);
                vertexConsumer.addVertex(cubeAt, 0, width, offset).setColor(255, hurtColor, hurtColor, 255).setUv(width, length).setOverlay(overlay).setLight(packedLight).setNormal(0.0F, -1.0F, 0.0F);
                vertexConsumer.addVertex(cubeAt, 0, -width, offset).setColor(255, hurtColor, hurtColor, 255).setUv(0, length).setOverlay(overlay).setLight(packedLight).setNormal(0.0F, -1.0F, 0.0F);
            });
            poseStack.popPose();
        }
    }

    private static void renderCubeFace(VertexConsumer vertexConsumer, Matrix4f matrix4f, int overlayCoords, int hurtColor, int packedLightIn,
                                       float f1, float f2, float f3, float f4, float f5, float f6, float f7, float f8, float textureScale) {
        vertexConsumer.addVertex(matrix4f, f1, f3, f5).setColor(255, hurtColor, hurtColor, 255).setUv(0, textureScale).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f3, f6).setColor(255, hurtColor, hurtColor, 255).setUv(textureScale, textureScale).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f4, f7).setColor(255, hurtColor, hurtColor, 255).setUv(textureScale, 0).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f1, f4, f8).setColor(255, hurtColor, hurtColor, 255).setUv(0, 0).setOverlay(overlayCoords).setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
    }

    /** The 1.21.1 code used LivingEntityRenderer.getOverlayCoords(entity, 0F); in 26.2 that takes a render state, which a non-living renderer has none of. */
    private static int overlayCoords(FerrouslimeEntity entity) {
        return OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        sepia = sepiaFlag;
    }
}
