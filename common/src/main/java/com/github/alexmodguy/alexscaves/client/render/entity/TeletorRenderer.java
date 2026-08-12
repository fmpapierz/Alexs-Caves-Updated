package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.github.alexmodguy.alexscaves.client.model.TeletorModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.TeletorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class TeletorRenderer extends MobRenderer<TeletorEntity, TeletorRenderer.RenderState, TeletorModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/teletor.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/teletor_glow.png");
    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/teletor_trail.png");
    /** Quads drawn per trail ribbon — the {@code sampleSize} of the 1.21.1 renderTrail loop. */
    private static final int TRAIL_SAMPLE_SIZE = 10;

    private final Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();

    public TeletorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new TeletorModel(), 0.5F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    /**
     * Everything the trails and the weapon bolts need lives on the entity, and {@code submit} only sees the
     * render state, so it is all resolved here: the trail sample ring, the head-relative offset the trails and
     * bolt origins are drawn from, and the {@link LightningRender#update} bookkeeping (a once-per-frame call,
     * and extract is the once-per-frame pass).
     */
    @Override
    public void extractRenderState(TeletorEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.hasTrail = entity.hasTrail();
        state.headModelPos = Vec3.ZERO;
        state.lightningRender = null;
        Entity weapon = entity.getWeapon();
        boolean boltsToWeapon = weapon != null && entity.isAlive() && weapon.isAlive();
        if (state.hasTrail || boltsToWeapon) {
            float yaw = entity.yBodyRotO + (entity.yBodyRot - entity.yBodyRotO) * partialTicks;
            // translateToHead walks the model's CURRENT box transforms, so the model must be posed for this
            // Teletor before it is read. LivingEntityRenderer.submit poses it too, but the bolt origins below
            // are consumed here in extract, so pose it explicitly rather than depending on the submit pass.
            this.getModel().setupAnim(entity, state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot);
            state.headModelPos = this.getModel().translateToHead(new Vec3(0, -0.4F, 0), yaw).scale(-1);
        }
        if (state.hasTrail) {
            for (int side = 0; side < 2; side++) {
                state.trailPositions[side][0] = entity.getTrailPosition(0, side, partialTicks);
                for (int sample = 0; sample < TRAIL_SAMPLE_SIZE; sample++) {
                    state.trailPositions[side][sample + 1] = entity.getTrailPosition(sample + 2, side, partialTicks);
                }
            }
        }
        if (boltsToWeapon) {
            Vec3 fromVec1 = entity.getHelmetPosition(0).add(state.headModelPos);
            Vec3 fromVec2 = entity.getHelmetPosition(1).add(state.headModelPos);
            Vec3 toVec = weapon.getPosition(partialTicks).add(0F, weapon.getBbHeight() * 0.5F - 0.1F + Math.sin((weapon.tickCount + partialTicks) * 0.1F) * 0.1F, 0F);

            int segCount = Mth.clamp((int) weapon.distanceTo(entity) + 2, 3, 30);
            float spreadFactor = Mth.clamp((10 - weapon.distanceTo(entity)) / 10F * 0.2F, 0.01F, 0.2F);

            LightningBoltData.BoltRenderInfo blueBoltData = new LightningBoltData.BoltRenderInfo(0.0F, spreadFactor, 0.0F, 0.0F, new Vector4f(0.2F, 0.2F, 0.8F, 0.8F), 0.1F);
            LightningBoltData.BoltRenderInfo redBoltData = new LightningBoltData.BoltRenderInfo(0.0F, spreadFactor, 0.0F, 0.0F, new Vector4f(0.8F, 0.2F, 0.2F, 0.8F), 0.1F);

            LightningBoltData bolt1 = new LightningBoltData(blueBoltData, fromVec1, toVec, segCount)
                    .size(0.1F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            LightningBoltData bolt2 = new LightningBoltData(redBoltData, fromVec2, toVec, segCount)
                    .size(0.1F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            LightningRender lightningRender = getLightingRender(entity.getUUID());
            lightningRender.update(entity, bolt1, partialTicks);
            lightningRender.update(weapon, bolt2, partialTicks);
            state.lightningRender = lightningRender;
        }
        if (!entity.isAlive()) {
            lightningRenderMap.remove(entity.getUUID());
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (state.hasTrail) {
            poseStack.pushPose();
            // Trail samples and bolt endpoints are absolute world positions, so undo the entity translation the
            // dispatcher applied and leave the pose at the world origin in camera space.
            poseStack.translate(-state.x, -state.y, -state.z);
            this.setupRotations(state, poseStack, 180.0F, 1.0F);
            poseStack.translate(state.headModelPos.x, state.headModelPos.y, state.headModelPos.z);
            submitTrail(state, 0, poseStack, submitNodeCollector, 0.2F, 0.2F, 0.8F, 0.8F, 240);
            submitTrail(state, 1, poseStack, submitNodeCollector, 0.8F, 0.2F, 0.2F, 0.8F, 240);
            poseStack.popPose();
        }
        if (state.lightningRender != null) {
            poseStack.pushPose();
            poseStack.translate(-state.x, -state.y, -state.z);
            this.setupRotations(state, poseStack, 180.0F, 1.0F);
            state.lightningRender.submit(ACEntityRenderHelper.partialTick(state), poseStack, submitNodeCollector);
            poseStack.popPose();
        }
    }

    /** The energy ribbon behind one helmet orb. Raw quads, so it goes straight to submitCustomGeometry. */
    private static void submitTrail(RenderState state, int side, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                    float trailR, float trailG, float trailB, float trailA, int packedLightIn) {
        float trailHeight = 0.2F;
        float trailZRot = 0;
        Vec3 topAngleVec = new Vec3(0, trailHeight, 0).zRot(trailZRot);
        Vec3 bottomAngleVec = new Vec3(0, -trailHeight, 0).zRot(trailZRot);
        Vec3[] points = state.trailPositions[side];
        if (points[0] == null) {
            return;
        }
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TRAIL_TEXTURE), (pose, vertexconsumer) -> {
            Matrix4f matrix4f = pose.pose();
            Vec3 drawFrom = points[0];
            for (int samples = 0; samples < TRAIL_SAMPLE_SIZE; samples++) {
                Vec3 sample = points[samples + 1];
                if (sample == null) {
                    return;
                }
                float u1 = samples / (float) TRAIL_SAMPLE_SIZE;
                float u2 = u1 + 1 / (float) TRAIL_SAMPLE_SIZE;

                Vec3 draw1 = drawFrom;
                Vec3 draw2 = sample;

                vertexconsumer.addVertex(matrix4f, (float) draw1.x + (float) bottomAngleVec.x, (float) draw1.y + (float) bottomAngleVec.y, (float) draw1.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 1F).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw2.x + (float) bottomAngleVec.x, (float) draw2.y + (float) bottomAngleVec.y, (float) draw2.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 1F).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw2.x + (float) topAngleVec.x, (float) draw2.y + (float) topAngleVec.y, (float) draw2.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 0).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                vertexconsumer.addVertex(matrix4f, (float) draw1.x + (float) topAngleVec.x, (float) draw1.y + (float) topAngleVec.y, (float) draw1.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 0).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                drawFrom = sample;
            }
        });
    }

    private LightningRender getLightingRender(UUID uuid) {
        return lightningRenderMap.computeIfAbsent(uuid, u -> new LightningRender());
    }

    @Override
    protected void scale(RenderState state, PoseStack poseStack) {
        poseStack.scale(0.9F, 0.9F, 0.9F);
    }

    @Override
    public boolean shouldRender(TeletorEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity weapon = entity.getWeapon();
            if (weapon != null) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = weapon.position();
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));

            }

            return false;
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends LivingEntityRenderState {
        public boolean hasTrail;
        /** World-space trail samples: {@code [side][0]} is sample 0, {@code [side][n]} is sample {@code n + 1}. */
        public final Vec3[][] trailPositions = new Vec3[2][TRAIL_SAMPLE_SIZE + 1];
        /** Negated model-space offset of the head, added to the trail/bolt origins. */
        public Vec3 headModelPos = Vec3.ZERO;
        public @Nullable LightningRender lightningRender;
    }

    class LayerGlow extends RenderLayer<RenderState, TeletorModel> {

        public LayerGlow() {
            super(TeletorRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            float alpha = (float) (1F + Math.sin(state.ageInTicks * 0.3F)) * 0.1F + 0.8F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW),
                    this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
        }
    }
}
