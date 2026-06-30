package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.FallingTreeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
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

    // TODO(26.2-render): reimplement block-stack drawing via SubmitNodeCollector submit pipeline.
    // Old render() iterated entity.getData() MovingBlockData, rotated based on fall direction/progress,
    // and drew each BlockState via BlockRenderer.renderSingleBlock. See git history for the full logic.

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
