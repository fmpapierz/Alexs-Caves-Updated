package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.FallingTreeBlockEntity;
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
        // TODO(26.2-render): reimplement the falling-tree block-stack drawing via the submit pipeline.
        // Old render() (1.21.1): pushPose, rotateBasedOnDirection(fallDirection, fallProgress^2 * 90),
        // then for each MovingBlockData in entity.getData() offset by data.getOffset(), applied the
        // ENTITYBLOCK_ANIMATED HorizontalDirectionalBlock.FACING yaw correction, and drew each BlockState
        // via Minecraft.getInstance().getBlockRenderer().renderSingleBlock(...).
        // 26.2 removed the MultiBufferSource-based renderSingleBlock; the block-in-entity submit path
        // (submitting a BlockStateModel through SubmitNodeCollector) is not yet wired up. Deferred to
        // match the sibling moving-block renderers (CrushedBlockRenderer, MovingMetalBlockRenderer).
        // rotateBasedOnDirection(...) is retained below for when the block submit path is reachable.
        super.submit(state, poseStack, submitNodeCollector, camera);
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
