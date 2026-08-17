package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaPartEntity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TremorzillaBeamModel;
import com.github.alexmodguy.alexscaves.client.model.TremorzillaModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.TremorzillaRiderLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class TremorzillaRenderer extends MobRenderer<TremorzillaEntity, TremorzillaRenderer.RenderState, TremorzillaModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro.png");
    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_glow.png");
    private static final Identifier TEXTURE_RETRO_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_glow.png");
    private static final Identifier TEXTURE_TECTONIC_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_glow.png");
    private static final Identifier TEXTURE_GLOW_POWERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_glow_powered.png");
    private static final Identifier TEXTURE_RETRO_GLOW_POWERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_glow_powered.png");
    private static final Identifier TEXTURE_TECTONIC_GLOW_POWERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_glow_powered.png");
    private static final Identifier TEXTURE_BEAM_INNER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_inner.png");
    private static final Identifier TEXTURE_RETRO_BEAM_INNER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_inner.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_INNER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_inner.png");
    private static final Identifier TEXTURE_BEAM_OUTER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_outer.png");
    private static final Identifier TEXTURE_RETRO_BEAM_OUTER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_outer.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_OUTER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_outer.png");
    private static final Identifier TEXTURE_BEAM_END_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_end_0.png");
    private static final Identifier TEXTURE_RETRO_BEAM_END_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_end_0.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_END_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_end_0.png");
    private static final Identifier TEXTURE_BEAM_END_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_end_1.png");
    private static final Identifier TEXTURE_RETRO_BEAM_END_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_end_1.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_END_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_end_1.png");
    private static final Identifier TEXTURE_BEAM_END_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_beam_end_2.png");
    private static final Identifier TEXTURE_RETRO_BEAM_END_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_retro_beam_end_2.png");
    private static final Identifier TEXTURE_TECTONIC_BEAM_END_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorzilla/tremorzilla_tectonic_beam_end_2.png");
    private static final HashMap<Integer, Vec3> mouthParticlePositions = new HashMap<>();
    private static final Vec3 MOUTH_TRANSFORM_POS = new Vec3(0, 1F, -1F);
    private static final TremorzillaBeamModel BEAM_END_MODEL = new TremorzillaBeamModel();
    private boolean sepia;

    public TremorzillaRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new TremorzillaModel(), 4.0F);
        this.addLayer(new LayerGlow());
        this.addLayer(new TremorzillaRiderLayer(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(TremorzillaEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.altSkin = entity.getAltSkin();
        state.powered = entity.isPowered();
        state.alive = entity.isAlive();
        state.entityId = entity.getId();
        state.tickCount = entity.tickCount;
        state.spikeDownAmount = entity.getClientSpikeDownAmount(partialTicks);
        state.beamProgress = entity.getBeamProgress(partialTicks);
        state.beamEndPosition = entity.getClientBeamEndPosition(partialTicks);
        state.swimAmount = entity.getSwimAmount(partialTicks);
        state.passengers.clear();
        if (entity.isVehicle()) {
            for (Entity passenger : entity.getPassengers()) {
                ACNestedEntityRenderer.Nested nested = ACNestedEntityRenderer.extractNested(passenger, partialTicks);
                if (nested != null) {
                    state.passengers.add(nested);
                }
            }
        }
    }

    @Override
    protected void scale(RenderState state, PoseStack poseStack) {
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.altSkin == 2 ? TEXTURE_TECTONIC : state.altSkin == 1 ? TEXTURE_RETRO : TEXTURE;
    }

    /**
     * The 1.21.1 {@code render} override, minus its shadow line: it set {@code this.shadowRadius = 4.0F *
     * entity.getScale()} every frame, which 26.2 does for us — {@code LivingEntityRenderer#getShadowRadius}
     * already returns the constructor's 4.0F multiplied by {@code state.scale} (and MobRenderer by
     * {@code ageScale}), so re-applying it here would square the scale.
     *
     * <p>Everything else is preserved in order: {@code straighten} before the body draw, then the beam and the
     * mouth-particle cache after it. {@code getMouthPosition} reads the model's CURRENT pose, and by this point
     * {@code super.submit} has posed the model for this state (both the body redirect and the layer pass call
     * {@code setupAnim}), exactly as {@code super.render} did in 1.21.1.</p>
     */
    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        this.model.straighten = sepia;
        super.submit(state, poseStack, submitNodeCollector, camera);
        // state.bodyRot IS Mth.rotLerp(partialTicks, yBodyRotO, yBodyRot) for anything not riding a living
        // entity, which a kaiju never is.
        float bodyYaw = state.bodyRot;
        float beamProgress = state.beamProgress;
        Vec3 beamEndVec = state.beamEndPosition;
        if (beamProgress > 0.0F && state.alive && beamEndVec != null) {
            Vec3 modelOffset = getModel().getMouthPosition(new Vec3(0, 0.1F, 0F)).yRot((float) (Math.PI - bodyYaw * ((float) Math.PI / 180F)));
            float ageInTicks = state.ageInTicks;
            float shakeByX = (float) Math.sin(ageInTicks * 4F) * 0.075F;
            float shakeByY = (float) Math.sin(ageInTicks * 4F + 1.2F) * 0.075F;
            float shakeByZ = (float) Math.sin(ageInTicks * 4F + 2.4F) * 0.075F;
            // state.x/y/z is entity.getPosition(partialTicks) — the same lerp, already done at extract time.
            Vec3 rawBeamPosition = beamEndVec.subtract(new Vec3(state.x, state.y, state.z).add(modelOffset));
            float length = (float) rawBeamPosition.length();
            Vec3 vec3 = rawBeamPosition.normalize();
            float xRot = (float) Math.acos(vec3.y);
            float yRot = (float) Math.atan2(vec3.z, vec3.x);
            float width = beamProgress * 1.5F;
            poseStack.pushPose();
            poseStack.translate(modelOffset.x + shakeByX, modelOffset.y + shakeByY, modelOffset.z + shakeByZ);
            poseStack.mulPose(Axis.YP.rotationDegrees(((Mth.PI / 2F) - yRot) * Mth.RAD_TO_DEG));
            poseStack.mulPose(Axis.XP.rotationDegrees((-(Mth.PI / 2F) + xRot) * Mth.RAD_TO_DEG));
            poseStack.mulPose(Axis.ZP.rotationDegrees(45));
            submitBeam(state, poseStack, submitNodeCollector, width, length, true, false);
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
                submitBeam(state, poseStack, submitNodeCollector, width, length, true, true);
            }
            submitBeam(state, poseStack, submitNodeCollector, width, length, false, false);
            poseStack.popPose();
        }
        mouthParticlePositions.put(state.entityId, this.model.getMouthPosition(MOUTH_TRANSFORM_POS));
    }

    public static Vec3 getMouthPositionFor(int entityId) {
        return mouthParticlePositions.get(entityId);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean normal, boolean translucent, boolean outline) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (translucent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (normal) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityTranslucent(resourcelocation);
        } else {
            return outline ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    /**
     * The radiation beam: one open-ended cone of raw quads (plus, for the inner pass, the flare model at the
     * far end). Raw geometry, so it goes straight to {@code submitCustomGeometry} — the vertex loop runs inside
     * the deferred lambda, and every scalar it needs is captured. The lights are the original's hard-coded 240,
     * not {@code state.lightCoords}: this beam was always full-bright.
     */
    private void submitBeam(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float width, float length, boolean inner, boolean glowSecondPass) {
        poseStack.pushPose();
        final int vertices;
        final RenderType beamType;
        final float speed;
        final float startAlpha = 1.0F;
        float endAlphaIn = 1.0F;
        if (inner) {
            vertices = 4;
            Identifier resourceLocation = state.altSkin == 2 ? TEXTURE_TECTONIC_BEAM_INNER : state.altSkin == 1 ? TEXTURE_RETRO_BEAM_INNER : TEXTURE_BEAM_INNER;
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get() && glowSecondPass) {
                beamType = ACRenderTypes.getTremorzillaBeam(resourceLocation, true);
                endAlphaIn = 0.5F;
            } else {
                beamType = ACRenderTypes.getTremorzillaBeam(resourceLocation, false);
            }
            speed = 0.5F;
        } else {
            vertices = 8;
            Identifier resourceLocation = state.altSkin == 2 ? TEXTURE_TECTONIC_BEAM_OUTER : state.altSkin == 1 ? TEXTURE_RETRO_BEAM_OUTER : TEXTURE_BEAM_OUTER;
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
                beamType = ACRenderTypes.getTremorzillaBeam(resourceLocation, true);
            } else {
                beamType = ACRenderTypes.getTremorzillaBeam(resourceLocation, false);
            }
            width += 0.25F;
            speed = 1F;
            endAlphaIn = 0.0F;
        }
        final float endAlpha = endAlphaIn;
        final float beamWidth = width;
        // ((float) entity.tickCount + partialTicks) is exactly state.ageInTicks.
        final float v = state.ageInTicks * -0.25F * speed;
        final float v1 = v + length * (inner ? 0.5F : 0.15F);
        submitNodeCollector.submitCustomGeometry(poseStack, beamType, (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            float f4 = -beamWidth;
            float f5 = 0;
            float f6 = 0.0F;
            for (int j = 0; j <= vertices; ++j) {
                float f7 = Mth.cos((float) Math.PI + (float) j * ((float) Math.PI * 2F) / (float) vertices) * beamWidth;
                float f8 = Mth.sin((float) Math.PI + (float) j * ((float) Math.PI * 2F) / (float) vertices) * beamWidth;
                float f9 = (float) j + 1;
                vertexConsumer.addVertex(matrix4f, f4 * 0.55F, f5 * 0.55F, 0.0F).setColor(1.0F, 1.0F, 1.0F, startAlpha).setUv(f6, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1.0F, 0.0F);
                vertexConsumer.addVertex(matrix4f, f4, f5, length).setColor(1.0F, 1.0F, 1.0F, endAlpha).setUv(f6, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1F, 0.0F);
                vertexConsumer.addVertex(matrix4f, f7, f8, length).setColor(1.0F, 1.0F, 1.0F, endAlpha).setUv(f9, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1F, 0.0F);
                vertexConsumer.addVertex(matrix4f, f7 * 0.55F, f8 * 0.55F, 0.0F).setColor(1.0F, 1.0F, 1.0F, startAlpha).setUv(f9, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(240).setNormal(0.0F, -1.0F, 0.0F);
                f4 = f7;
                f5 = f8;
                f6 = f9;
            }
        });
        if (inner) {
            RenderType endType;
            if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get() && glowSecondPass) {
                endType = ACRenderTypes.getTremorzillaBeam(getEndBeamTexture(state), true);
            } else {
                endType = ACRenderTypes.getTremorzillaBeam(getEndBeamTexture(state), false);
            }
            poseStack.pushPose();
            poseStack.translate(0, 0, length - 1.5F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(45));
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.scale(beamWidth, beamWidth, beamWidth);
            // BEAM_END_MODEL is a shared static and submitCustomGeometry defers, so the reset is a beforeRender.
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, endType, BEAM_END_MODEL, 240,
                    OverlayTexture.NO_OVERLAY, -1, BEAM_END_MODEL::resetToDefaultPose);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static Identifier getEndBeamTexture(RenderState state) {
        int time = state.tickCount / 2 % 3;
        switch (time) {
            case 0:
                return state.altSkin == 2 ? TEXTURE_TECTONIC_BEAM_END_0 : state.altSkin == 1 ? TEXTURE_RETRO_BEAM_END_0 : TEXTURE_BEAM_END_0;
            case 1:
                return state.altSkin == 2 ? TEXTURE_TECTONIC_BEAM_END_1 : state.altSkin == 1 ? TEXTURE_RETRO_BEAM_END_1 : TEXTURE_BEAM_END_1;
            case 2:
                return state.altSkin == 2 ? TEXTURE_TECTONIC_BEAM_END_2 : state.altSkin == 1 ? TEXTURE_RETRO_BEAM_END_2 : TEXTURE_BEAM_END_2;
        }
        return state.altSkin == 2 ? TEXTURE_TECTONIC_BEAM_END_0 : state.altSkin == 1 ? TEXTURE_RETRO_BEAM_END_0 : TEXTURE_BEAM_END_0;
    }

    private static Identifier getGlowTexture(int altSkin, boolean powered) {
        if (powered) {
            return altSkin == 2 ? TEXTURE_TECTONIC_GLOW_POWERED : altSkin == 1 ? TEXTURE_RETRO_GLOW_POWERED : TEXTURE_GLOW_POWERED;
        }
        return altSkin == 2 ? TEXTURE_TECTONIC_GLOW : altSkin == 1 ? TEXTURE_RETRO_GLOW : TEXTURE_GLOW;
    }

    @Override
    public boolean shouldRender(TremorzillaEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity part : entity.getMultiParts()) {
                // getBoundingBoxForCulling, not getBoundingBox: TremorzillaPartEntity inflates by (2, 0.5, 2) and
                // that is what 1.21.1 culled the parts against. The port dropped the inflation on all five tail
                // segments by reading the bare hitbox here.
                AABB box = part instanceof TremorzillaPartEntity zillaPart
                        ? zillaPart.getBoundingBoxForCulling() : part.getBoundingBox();
                if (camera.isVisible(box)) {
                    return true;
                }
            }
            if(entity.isFiring()){
                Vec3 endBeam = entity.getClientBeamEndPosition(1.0F);
                if (endBeam != null) {
                    Vec3 vec3 = entity.getBeamShootFrom(1.0F);
                    return camera.isVisible(new AABB(endBeam.x, endBeam.y, endBeam.z, vec3.x, vec3.y, vec3.z));
                }
            }
            return false;
        }
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    public static class RenderState extends LivingEntityRenderState {
        public int altSkin;
        public boolean powered;
        public boolean alive = true;
        public int entityId;
        public int tickCount;
        public float spikeDownAmount;
        public float beamProgress;
        public float swimAmount;
        public @Nullable Vec3 beamEndPosition;
        public final List<ACNestedEntityRenderer.Nested> passengers = new ArrayList<>();
    }

    class LayerGlow extends RenderLayer<RenderState, TremorzillaModel> {

        public LayerGlow() {
            super(TremorzillaRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            TremorzillaModel model = this.getParentModel();
            float normalAlpha = ((float) (Math.sin(state.ageInTicks * 0.2F)) * 0.15F + 0.5F);
            float spikeDownAmount = state.spikeDownAmount;
            RenderType normalGlowType = ACRenderTypes.getEyesAlphaEnabled(getGlowTexture(state.altSkin, state.powered));
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, normalGlowType, model, state, lightCoords,
                    ColorUtil.packColor(1.0F, 1.0F, 1.0F, normalAlpha));
            if (spikeDownAmount > 0) {
                RenderType spikeGlowType;
                if (AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
                    spikeGlowType = ACRenderTypes.getTremorzillaBeam(getGlowTexture(state.altSkin, true), true);
                } else {
                    spikeGlowType = normalGlowType;
                }
                // showSpikesBasedOnProgress hides most of the body for this one draw, so the toggle and its undo
                // both have to run inside the deferred geometry lambda.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, spikeGlowType, model, state, lightCoords, -1,
                        () -> model.showSpikesBasedOnProgress(spikeDownAmount, 0.0F), model::showAllSpikes);
            }
        }
    }
    /**
     * Restores the branch the part walk never covered. In 1.21.1 the super.shouldRender that runs FIRST read
     * the entity own inflated box and the part loop ran on top of it; 26.2 moved that first read onto the
     * renderer and defaulted it to the bare hitbox, silently dropping the body box. This adds no second
     * traversal -- it only changes what super.shouldRender tests, and it can only widen, never narrow.
     */
    @Override
    protected AABB getBoundingBoxForCulling(TremorzillaEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
