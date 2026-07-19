package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BoundroidModel;
import com.github.alexmodguy.alexscaves.client.model.QuarrySmasherModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.QuarrySmasherEntity;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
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
    private static final Identifier TEXTURE_CHAIN = Identifier.withDefaultNamespace("textures/block/chain.png");
    private static final Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();
    private static final LightningBoltData.BoltRenderInfo LIGHTNING_BOLT_INFO = new LightningBoltData.BoltRenderInfo(0.0F, 0.01F, 0.3F, 0.6F, new Vector4f(0.71F, 0.76F, 0.95F, 0.3F), 0);


    public QuarrySmasherRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    public boolean shouldRender(QuarrySmasherEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity part : entity.getMultiParts()) {
                if (camera.isVisible(part.getBoundingBox())) {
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

        // Main quarry-smasher body: cutout base texture + glow eyes layer (fades in as the machine activates).
        poseStack.pushPose();
        poseStack.translate(0.0D, 1.5F, 0.0D);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        QUARRY_SMASHER_MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        // TODO(26.2-render): getLightColor was removed; using full-bright (240) for the base layer.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), QUARRY_SMASHER_MODEL,
                240, OverlayTexture.NO_OVERLAY, -1);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW), QUARRY_SMASHER_MODEL,
                240, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1F - inactive, 1.0F, 1.0F, 1.0F));
        poseStack.popPose();

        // Boundroid head part (the winch head that dangles above the body).
        if (entity.headPart != null && entity.tickCount > 0) {
            Vec3 boundroidTop = entity.headPart.getPosition(partialTicks).subtract(entity.getPosition(partialTicks));

            poseStack.pushPose();
            poseStack.translate(boundroidTop.x, boundroidTop.y, boundroidTop.z);
            poseStack.translate(0.0D, 1.5F, 0.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(180));
            BOUNDROID_MODEL.animateForQuarry(ageInTicks, Math.max(headStill, inactive));
            // TODO(26.2-render): getLightColor was removed; using full-bright (240) for the boundroid head.
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE_BOUNDROID), BOUNDROID_MODEL,
                    240, OverlayTexture.NO_OVERLAY, -1);
            poseStack.popPose();

            // TODO(26.2-render, basic): the hanging chain (BoundroidWinchRenderer.renderChain) is not yet
            //  re-submitted through the 26.2 pipeline. renderChain still takes a MultiBufferSource-derived
            //  VertexConsumer; porting it needs a submitCustomGeometry wrapper over the chain geometry.
            //  chainTo/chainOffset math preserved here for the future pass:
            //    Vec3 chainOffset = new Vec3(0, -0.75F, 0);
            //    Vec3 chainTo = entity.getPosition(partialTicks).add(chainOffset)
            //            .subtract(entity.headPart.getPosition(partialTicks).add(0, -0.25F, 0));
        }

        // TODO(26.2-render, basic): the four lightning bolts (LightningRender) from the mining-area corners to
        //  the arms are omitted. LightningRender.render/update take a MultiBufferSource and mutate per-entity
        //  (lightningRenderMap) state; both the bolt update loop and the draw must move onto the submit pipeline
        //  / extractRenderState. LIGHTNING_BOLT_INFO, LIGHTNING mapping, lastMiningArea corner math, and
        //  getLightingRender(uuid) are retained above for that future pass.

        if (entity.isRemoved() && lightningRenderMap.containsKey(entity.getUUID())) {
            lightningRenderMap.remove(entity.getUUID());
        }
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
