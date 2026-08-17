package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.QuarrySmasherHeadEntity;

import net.minecraft.world.phys.AABB;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BoundroidModel;
import com.github.alexmodguy.alexscaves.client.model.QuarrySmasherModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.item.QuarrySmasherEntity;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QuarrySmasherRenderer extends EntityRenderer<QuarrySmasherEntity, EntityRenderState> {

    private static final QuarrySmasherModel QUARRY_SMASHER_MODEL = new QuarrySmasherModel();
    private static final BoundroidModel BOUNDROID_MODEL = new BoundroidModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/quarry_smasher.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/quarry_smasher_glow.png");
    private static final Identifier TEXTURE_BOUNDROID = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid_quarry.png");
    private static final Identifier TEXTURE_CHAIN = Identifier.withDefaultNamespace("textures/block/iron_chain.png");
    private static final Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();
    private static final LightningBoltData.BoltRenderInfo LIGHTNING_BOLT_INFO = new LightningBoltData.BoltRenderInfo(0.0F, 0.01F, 0.3F, 0.6F, new Vector4f(0.71F, 0.76F, 0.95F, 0.3F), 0);


    public QuarrySmasherRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public boolean shouldRender(QuarrySmasherEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity part : entity.getMultiParts()) {
                // getBoundingBoxForCulling, not getBoundingBox: QuarrySmasherHeadEntity inflates by (1, 1, 1) and
                // that is what 1.21.1 culled against. The dangling head lost its reach when the port read the
                // bare hitbox here.
                AABB box = part instanceof QuarrySmasherHeadEntity headPart
                        ? headPart.getBoundingBoxForCulling() : part.getBoundingBox();
                if (camera.isVisible(box)) {
                    return true;
                }
            }
            return entity.lastMiningArea != null && camera.isVisible(entity.lastMiningArea);
        }
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        QuarrySmasherEntity entity = ACEntityRenderHelper.source(state, QuarrySmasherEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        float ageInTicks = entity.tickCount + partialTicks;
        float inactive = entity.getInactiveProgress(partialTicks);
        float headStill = entity.getHeadGroundProgress(partialTicks);
        // The old packedLightIn: EntityRenderer#extractRenderState already stores getPackedLightCoords here.
        final int light = state.lightCoords;

        // Main quarry-smasher body: cutout base texture + glow eyes layer (fades in as the machine activates).
        // Both models here are shared statics and submitCustomGeometry DEFERS the draw, so the pose is applied
        // inside the deferred lambda -- posing up front would let every smasher on screen draw the last one's pose.
        Runnable poseSmasher = () -> QUARRY_SMASHER_MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        poseStack.pushPose();
        poseStack.translate(0.0D, 1.5F, 0.0D);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), QUARRY_SMASHER_MODEL,
                light, OverlayTexture.NO_OVERLAY, -1, poseSmasher);
        // The glow layer is full-bright in the 1.21.1 original too, so the 240 here is not a light-lookup stub.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW), QUARRY_SMASHER_MODEL,
                240, OverlayTexture.NO_OVERLAY, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1F - inactive), poseSmasher);
        poseStack.popPose();

        // Four lightning bolts from the corners of the mining area up to the arms. LightningRender#submit is the
        // 26.2 replacement for the old render(partialTicks, poseStack, MultiBufferSource): it ticks the tracked
        // bolts and submits each as custom geometry with the vanilla lightning render type.
        if (!entity.isInactive() && entity.lastMiningArea != null) {
            LightningRender lightningRender = getLightingRender(entity.getUUID());
            Vec3 position = entity.getPosition(partialTicks);

            // Bolt endpoints are absolute world coordinates, so undo the entity translation first.
            poseStack.pushPose();
            poseStack.translate(-position.x, -position.y, -position.z);
            lightningRender.submit(partialTicks, poseStack, submitNodeCollector);
            poseStack.popPose();

            float armStickyOuty = 0.8F;
            Vec3 corner1 = new Vec3(entity.lastMiningArea.minX + 0.5F, entity.lastMiningArea.minY + 0.5F, entity.lastMiningArea.minZ + 0.5F);
            Vec3 corner2 = new Vec3(entity.lastMiningArea.maxX + 0.5F, entity.lastMiningArea.minY + 0.5F, entity.lastMiningArea.minZ + 0.5F);
            Vec3 corner3 = new Vec3(entity.lastMiningArea.minX + 0.5F, entity.lastMiningArea.minY + 0.5F, entity.lastMiningArea.maxZ + 0.5F);
            Vec3 corner4 = new Vec3(entity.lastMiningArea.maxX + 0.5F, entity.lastMiningArea.minY + 0.5F, entity.lastMiningArea.maxZ + 0.5F);

            int segCount = Mth.clamp((int) Math.ceil(0.3F * corner1.horizontalDistance()), 3, 30);
            LightningBoltData bolt1 = new LightningBoltData(LIGHTNING_BOLT_INFO, corner1, position.add(-0.7F, armStickyOuty, -0.7F), segCount)
                    .size(0.3F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            LightningBoltData bolt2 = new LightningBoltData(LIGHTNING_BOLT_INFO, corner2, position.add(0.7F, armStickyOuty, -0.7F), segCount)
                    .size(0.3F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            LightningBoltData bolt3 = new LightningBoltData(LIGHTNING_BOLT_INFO, corner3, position.add(-0.7F, armStickyOuty, 0.7F), segCount)
                    .size(0.3F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            LightningBoltData bolt4 = new LightningBoltData(LIGHTNING_BOLT_INFO, corner4, position.add(0.7F, armStickyOuty, 0.7F), segCount)
                    .size(0.3F)
                    .lifespan(1)
                    .spawn(LightningBoltData.SpawnFunction.CONSECUTIVE)
                    .fade(LightningBoltData.FadeFunction.NONE);
            if (!Minecraft.getInstance().isPaused()) {
                lightningRender.update(1, bolt1, partialTicks);
                lightningRender.update(2, bolt2, partialTicks);
                lightningRender.update(3, bolt3, partialTicks);
                lightningRender.update(4, bolt4, partialTicks);
            }
        }

        // Boundroid head part (the winch head that dangles above the body) plus the chain hanging from it.
        if (entity.headPart != null && entity.tickCount > 0) {
            Vec3 boundroidTop = entity.headPart.getPosition(partialTicks).subtract(entity.getPosition(partialTicks));

            Runnable poseBoundroid = () -> BOUNDROID_MODEL.animateForQuarry(ageInTicks, Math.max(headStill, inactive));
            poseStack.pushPose();
            poseStack.translate(boundroidTop.x, boundroidTop.y, boundroidTop.z);
            poseStack.translate(0.0D, 1.5F, 0.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(180));
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE_BOUNDROID), BOUNDROID_MODEL,
                    light, OverlayTexture.NO_OVERLAY, -1, poseBoundroid);
            poseStack.popPose();

            Vec3 chainOffset = new Vec3(0, -0.75F, 0);
            final Vec3 chainTo = entity.getPosition(partialTicks).add(chainOffset).subtract(entity.headPart.getPosition(partialTicks).add(0, -0.25F, 0));
            poseStack.pushPose();
            poseStack.translate(boundroidTop.x - chainOffset.x, boundroidTop.y - chainOffset.y, boundroidTop.z - chainOffset.z);
            // Raw chain quads rather than a model, so submitCustomGeometry directly. 26.2 renamed
            // entityCutoutNoCull to entityCutout (entityCutoutCull is the culled variant).
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE_CHAIN), (p, vertexConsumer) -> {
                PoseStack ps = new PoseStack();
                // Copies pose, normal AND trustedNormals; a bare pose copy leaves an identity normal matrix.
                ps.last().set(p);
                BoundroidWinchRenderer.renderChain(chainTo, ps, vertexConsumer, light, OverlayTexture.NO_OVERLAY);
            });
            poseStack.popPose();
        }

        if (entity.isRemoved() && lightningRenderMap.containsKey(entity.getUUID())) {
            lightningRenderMap.remove(entity.getUUID());
        }

        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private LightningRender getLightingRender(UUID uuid) {
        if (lightningRenderMap.get(uuid) == null) {
            lightningRenderMap.put(uuid, new LightningRender());
        }
        return lightningRenderMap.get(uuid);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
