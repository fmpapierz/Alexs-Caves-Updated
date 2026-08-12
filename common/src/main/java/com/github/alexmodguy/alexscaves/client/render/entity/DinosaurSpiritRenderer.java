package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GrottoceratopsModel;
import com.github.alexmodguy.alexscaves.client.model.SubterranodonModel;
import com.github.alexmodguy.alexscaves.client.model.TremorsaurusModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.DinosaurSpiritEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class DinosaurSpiritRenderer extends EntityRenderer<DinosaurSpiritEntity, EntityRenderState> {

    private static final Identifier SUBTERRANODON_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/subterranodon.png");
    private static final Identifier TREMORSAURUS_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorsaurus.png");
    private static final Identifier GROTTOCERATOPS_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops.png");
    private static final SubterranodonModel SUBTERRANODON_MODEL = new SubterranodonModel();
    private static final TremorsaurusModel TREMORSAURUS_MODEL = new TremorsaurusModel();
    private static final GrottoceratopsModel GROTTOCERATOPS_MODEL = new GrottoceratopsModel();

    public DinosaurSpiritRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        DinosaurSpiritEntity entity = ACEntityRenderHelper.source(state, DinosaurSpiritEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        poseStack.pushPose();
        poseStack.translate(0.0D, 1.5D, 0.0D);
        if (entity.getDinosaurType() == DinosaurSpiritEntity.DinosaurType.GROTTOCERATOPS) {
            Player player = entity.getUsingPlayer();
            if (player != null) {
                Vec3 playerPos = player.getPosition(partialTicks);
                Vec3 dinoPos = entity.getPosition(partialTicks);
                double d1 = playerPos.z - dinoPos.z;
                double d2 = playerPos.x - dinoPos.x;
                float f = (-((float) Mth.atan2(d2, d1)) * (180F / (float) Math.PI));
                poseStack.mulPose(Axis.YP.rotationDegrees(-f));
            }
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(180 - entity.getViewYRot(partialTicks)));
        }
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.mulPose(Axis.XN.rotationDegrees(entity.getViewXRot(partialTicks)));
        float ghostAlpha = entity.getFadeIn(partialTicks);
        // NOTE(26.2-render): the original save/restored MODEL.young around each draw; the 'young' field
        // moved off the model onto the render state in 26.2 (the models' renderToBuffer already forces the
        // adult path), so there is nothing to toggle here.
        switch (entity.getDinosaurType()) {
            case SUBTERRANODON:
                // Submit the model's own (r,g,b,a) draw directly so the ghost alpha is preserved; the render
                // type is the one the original bound the buffer for (ACRenderTypes.getRedGhost).
                submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getRedGhost(SUBTERRANODON_TEXTURE), (pose, vertexConsumer) -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(pose.pose());
                    ps.last().normal().set(pose.normal());
                    SUBTERRANODON_MODEL.animateSpirit(entity, partialTicks);
                    SUBTERRANODON_MODEL.renderToBuffer(ps, vertexConsumer, 240, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, ghostAlpha);
                });
                break;
            case GROTTOCERATOPS:
                submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getRedGhost(GROTTOCERATOPS_TEXTURE), (pose, vertexConsumer) -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(pose.pose());
                    ps.last().normal().set(pose.normal());
                    GROTTOCERATOPS_MODEL.animateSpirit(entity, partialTicks);
                    GROTTOCERATOPS_MODEL.renderSpiritToBuffer(ps, vertexConsumer, 240, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, ghostAlpha);
                });
                break;
            case TREMORSAURUS:
                submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getRedGhost(TREMORSAURUS_TEXTURE), (pose, vertexConsumer) -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(pose.pose());
                    ps.last().normal().set(pose.normal());
                    TREMORSAURUS_MODEL.animateSpirit(entity, partialTicks);
                    TREMORSAURUS_MODEL.renderSpiritToBuffer(ps, vertexConsumer, 240, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, ghostAlpha);
                });
                break;
        }
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return SUBTERRANODON_TEXTURE;
    }
}
