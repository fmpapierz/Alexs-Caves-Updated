package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TeletorModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.TeletorEntity;
import com.github.alexthe666.citadel.client.render.LightningBoltData;
import com.github.alexthe666.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class TeletorRenderer extends MobRenderer<TeletorEntity, LivingEntityRenderState, TeletorModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/teletor.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/teletor_glow.png");
    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/teletor_trail.png");

    private Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();

    public TeletorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new TeletorModel(), 0.5F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new com.github.alexmodguy.alexscaves.client.render.ACEntityRenderState();
    }

    @Override
    public void extractRenderState(TeletorEntity entity, LivingEntityRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (state instanceof com.github.alexmodguy.alexscaves.client.render.ACEntityRenderState acs) {
            acs.acEntity = entity;
            acs.acPartialTick = partialTick;
        }
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
        poseStack.scale(0.9F, 0.9F, 0.9F);
    }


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

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    // TODO(26.2-render): the old render() override drew, after super.render(), the Teletor's energy trails
    // (renderTrail) and the lightning bolts (LightningRender) between the entity and its weapon, plus cleaned up
    // the per-UUID LightningRender map when the entity died. This needs entity/weapon positions copied into a
    // custom render state and re-submitted through the SubmitNodeCollector pipeline in the runtime render pass.
    // The renderTrail/getLightingRender helpers and the lightningRenderMap field are kept (commented) below for recovery.
    private LightningRender getLightingRender(UUID uuid) {
        if (lightningRenderMap.get(uuid) == null) {
            lightningRenderMap.put(uuid, new LightningRender());
        }
        return lightningRenderMap.get(uuid);
    }

    /* TODO(26.2-render): legacy render()/renderTrail bodies preserved for the runtime render pass.
       They used setupRotations(entity,...), getModel().translateToHead(...), RenderType.entityTranslucent(...)
       and direct VertexConsumer/Matrix writes, all of which were replaced by the render-state + SubmitNodeCollector
       pipeline in 26.2. Re-express against a custom Teletor render state when implementing real rendering.

    public void render(TeletorEntity entityIn, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferIn, int packedLightIn) {
        double x = Mth.lerp(partialTicks, entityIn.xOld, entityIn.getX());
        double y = Mth.lerp(partialTicks, entityIn.yOld, entityIn.getY());
        double z = Mth.lerp(partialTicks, entityIn.zOld, entityIn.getZ());
        float yaw = entityIn.yBodyRotO + (entityIn.yBodyRot - entityIn.yBodyRotO) * partialTicks;
        if (entityIn.hasTrail()) {
            renderTrail(entityIn, 0, partialTicks, poseStack, bufferIn, 0.2F, 0.2F, 0.8F, 0.8F, 240);
            renderTrail(entityIn, 1, partialTicks, poseStack, bufferIn, 0.8F, 0.2F, 0.2F, 0.8F, 240);
        }
        Entity weapon = entityIn.getWeapon();
        if (weapon != null && entityIn.isAlive() && weapon.isAlive()) {
            Vec3 fromVec1 = entityIn.getHelmetPosition(0);
            Vec3 fromVec2 = entityIn.getHelmetPosition(1);
            Vec3 toVec = weapon.getPosition(partialTicks);
            int segCount = Mth.clamp((int) weapon.distanceTo(entityIn) + 2, 3, 30);
            float spreadFactor = Mth.clamp((10 - weapon.distanceTo(entityIn)) / 10F * 0.2F, 0.01F, 0.2F);
            LightningBoltData.BoltRenderInfo blueBoltData = new LightningBoltData.BoltRenderInfo(0.0F, spreadFactor, 0.0F, 0.0F, new Vector4f(0.2F, 0.2F, 0.8F, 0.8F), 0.1F);
            LightningBoltData.BoltRenderInfo redBoltData = new LightningBoltData.BoltRenderInfo(0.0F, spreadFactor, 0.0F, 0.0F, new Vector4f(0.8F, 0.2F, 0.2F, 0.8F), 0.1F);
            LightningBoltData bolt1 = new LightningBoltData(blueBoltData, fromVec1, toVec, segCount).size(0.1F).lifespan(1).spawn(LightningBoltData.SpawnFunction.CONSECUTIVE).fade(LightningBoltData.FadeFunction.NONE);
            LightningBoltData bolt2 = new LightningBoltData(redBoltData, fromVec2, toVec, segCount).size(0.1F).lifespan(1).spawn(LightningBoltData.SpawnFunction.CONSECUTIVE).fade(LightningBoltData.FadeFunction.NONE);
            LightningRender lightningRender = getLightingRender(entityIn.getUUID());
            lightningRender.update(entityIn, bolt1, partialTicks);
            lightningRender.update(weapon, bolt2, partialTicks);
            lightningRender.render(partialTicks, poseStack, bufferIn);
        }
        if (!entityIn.isAlive() && lightningRenderMap.containsKey(entityIn.getUUID())) {
            lightningRenderMap.remove(entityIn.getUUID());
        }
    }

    private void renderTrail(TeletorEntity entityIn, int side, float partialTicks, PoseStack poseStack, MultiBufferSource bufferIn, float trailR, float trailG, float trailB, float trailA, int packedLightIn) {
        int sampleSize = 10;
        Vec3 topAngleVec = new Vec3(0, 0.2F, 0);
        Vec3 bottomAngleVec = new Vec3(0, -0.2F, 0);
        Vec3 drawFrom = entityIn.getTrailPosition(0, side, partialTicks);
        VertexConsumer vertexconsumer = bufferIn.getBuffer(RenderType.entityTranslucent(TRAIL_TEXTURE));
        for (int samples = 0; samples < sampleSize; samples++) {
            Vec3 sample = entityIn.getTrailPosition(samples + 2, side, partialTicks);
            Matrix4f matrix4f = poseStack.last().pose();
            vertexconsumer.addVertex(matrix4f, (float) (drawFrom.x + bottomAngleVec.x), (float) (drawFrom.y + bottomAngleVec.y), (float) (drawFrom.z + bottomAngleVec.z)).setColor(trailR, trailG, trailB, trailA).setUv(0, 1F).setOverlay(NO_OVERLAY).setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
            drawFrom = sample;
        }
    }
    */

    class LayerGlow extends RenderLayer<LivingEntityRenderState, TeletorModel> {

        public LayerGlow() {
            super(TeletorRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): glow layer. Was: getParentModel().renderToBuffer(poseStack, getEyesAlphaEnabled(TEXTURE_GLOW),
            // light, getOverlayCoords(entity,0), packColor(1,1,1, sin(ageInTicks*0.3)*0.1+0.8)). Re-submit via SubmitNodeCollector.
        }
    }
}

