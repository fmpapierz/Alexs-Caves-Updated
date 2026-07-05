package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.FerrouslimeModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.living.FerrouslimeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.world.phys.Vec3;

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
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        // TODO(26.2-render): the original used the packed light passed into render(); the 26.2 submit
        // path does not surface it here, so we fall back to full-bright. Wire in state light when the
        // custom render state carries it.
        int light = 240;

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
        poseStack.popPose();

        // TODO(26.2-render): the translucent gel cube (renderGel) and animated gel spikes (renderGelSpikes)
        // were built from raw VertexConsumer.addVertex() cube/triangle faces via ACRenderTypes.getGel /
        // getGelTriangles (or getBookWidget when sepia/fake). That procedural geometry needs a custom
        // submitCustomGeometry draw that reproduces those quads directly (ACEntityRenderHelper.submit only
        // re-renders a BasicEntityModel), plus the hurt-flash tint from entity.hurtTime/deathTime. Left as a
        // basic port for now — see git history (9cf97b2) for the full renderGel/renderGelSpikes helpers.
    }

    private void renderHead(FerrouslimeEntity entity, float partialTicks, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight) {
        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTicks, entity.yHeadRotO, entity.yHeadRot) - bodyYaw;
        float headPitch = Mth.rotLerp(partialTicks, entity.xRotO, entity.getXRot());
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(180));
        FERROUSLIME_MODEL.setupAnim(entity, 0, 0, entity.tickCount + partialTicks, headYaw, headPitch);
        // TODO(26.2-render): sepia (book widget) render types are not ported here; always uses the world
        // render types. NO_OVERLAY replaces the original hurt-overlay coords.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), FERROUSLIME_MODEL,
                packedLight, OverlayTexture.NO_OVERLAY, -1);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYES), FERROUSLIME_MODEL,
                packedLight, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        sepia = sepiaFlag;
    }
}
