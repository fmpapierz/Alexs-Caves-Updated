package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.MovingMetalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

public class MovingMetalBlockRenderer extends EntityRenderer<MovingMetalBlockEntity, EntityRenderState> {

    public MovingMetalBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): reimplement the moving-metal block-stack drawing via the submit pipeline.
        // Old render() (1.21.1): for each MovingBlockData in entity.getData() whose BlockState is not
        // RenderShape.INVISIBLE, pushPose, translate(-0.5,-0.5,-0.5), translate by data.getOffset()
        // (x/y/z), and for ENTITYBLOCK_ANIMATED states with HorizontalDirectionalBlock.FACING apply the
        // facing.toYRot() yaw correction about the block center, then drew each BlockState via
        // Minecraft.getInstance().getBlockRenderer().renderSingleBlock(blockstate, stack, source, light,
        // OverlayTexture.NO_OVERLAY), and finally popPose.
        // 26.2 removed the MultiBufferSource-based BlockRenderDispatcher.renderSingleBlock; the
        // block-in-entity submit path (submitting a BlockStateModel through SubmitNodeCollector) is not
        // yet wired up. Deferred to match the sibling moving-block renderers (CrushedBlockRenderer,
        // FallingTreeBlockRenderer).
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
