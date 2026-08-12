package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.FallingTreeBlockEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.MovingBlockData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

public class FallingTreeBlockRenderer extends EntityRenderer<FallingTreeBlockEntity, EntityRenderState> {

    public FallingTreeBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        FallingTreeBlockEntity entity = ACEntityRenderHelper.source(state, FallingTreeBlockEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        poseStack.pushPose();
        float fallProgress = entity.getFallProgress(partialTicks);
        rotateBasedOnDirection(poseStack, entity.getFallDirection(), fallProgress * fallProgress * 90F);
        for (MovingBlockData data : entity.getData()) {
            poseStack.pushPose();
            poseStack.translate(-0.5D, -0.5D, -0.5D);
            poseStack.translate(data.getOffset().getX(), data.getOffset().getY(), data.getOffset().getZ());
            ACEntityRenderHelper.submitBlock(submitNodeCollector, poseStack, data.getState(), entity, state.outlineColor);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void rotateBasedOnDirection(PoseStack poseStack, Direction fallDirection, float f) {
        switch (fallDirection) {
            case NORTH:
                poseStack.mulPose(Axis.XN.rotationDegrees(f));
                break;
            case SOUTH:
                poseStack.mulPose(Axis.XP.rotationDegrees(f));
                break;
            case EAST:
                poseStack.mulPose(Axis.ZN.rotationDegrees(f));
                break;
            case WEST:
                poseStack.mulPose(Axis.ZP.rotationDegrees(f));
                break;
        }
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
