package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.ThrownWasteDrumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

public class ThrownWasteDrumEntityRenderer extends EntityRenderer<ThrownWasteDrumEntity, EntityRenderState> {

    public ThrownWasteDrumEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        ThrownWasteDrumEntity entity = ACEntityRenderHelper.source(state, ThrownWasteDrumEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        float ageInTicks = entity.tickCount + partialTicks;
        float progress = (entity.getOnGroundFor() + partialTicks) / ThrownWasteDrumEntity.MAX_TIME;
        if (progress > 1.0F) {
            return;
        }
        float expandScale = 1F + (float) Math.sin(progress * progress * Math.PI) * 0.5F;
        poseStack.pushPose();
        poseStack.scale(1F, 1 - progress * 0.03F, 1F);
        poseStack.pushPose();
        poseStack.scale(expandScale, expandScale - progress * 0.3F, expandScale);
        poseStack.translate(0D, 0.5D, 0D);
        if (entity.onGround()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
        } else {
            poseStack.mulPose(Axis.YN.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees((float) (ageInTicks * 25)));
        }
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        // The heat-up tint: the drum reddens as it swells, exactly as the 1.21.1 renderer did by walking the
        // baked quads itself (r = 1 - progress*0.5, g = 1 + progress, b = 1 - progress).
        ACEntityRenderHelper.submitBlockTinted(submitNodeCollector, poseStack,
                ACBlockRegistry.WASTE_DRUM.get().defaultBlockState(), entity,
                ARGB.colorFromFloat(1.0F, Mth.clamp(1.0F - progress * 0.5F, 0.0F, 1.0F),
                        Mth.clamp(1.0F + progress, 0.0F, 1.0F), Mth.clamp(1.0F - progress, 0.0F, 1.0F)),
                state.lightCoords);
        poseStack.popPose();
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
