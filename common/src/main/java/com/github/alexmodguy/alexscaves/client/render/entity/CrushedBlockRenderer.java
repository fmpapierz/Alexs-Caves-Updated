package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.CrushedBlockEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.MovingBlockData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class CrushedBlockRenderer extends EntityRenderer<CrushedBlockEntity, EntityRenderState> {

    public CrushedBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        CrushedBlockEntity entity = ACEntityRenderHelper.source(state, CrushedBlockEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        ClientLevel level = entity.level() instanceof ClientLevel clientLevel ? clientLevel : null;
        poseStack.pushPose();
        float crush = entity.getCrushProgress(partialTicks);
        poseStack.translate(0F, crush * -0.5F, 0F);
        poseStack.scale(1F, 1F - crush, 1F);
        poseStack.pushPose();
        for (MovingBlockData data : entity.getData()) {
            BlockState blockstate = data.getState();
            // 26.2: RenderShape now only has INVISIBLE and MODEL (ENTITYBLOCK_ANIMATED was removed, so the old
            // HorizontalDirectionalBlock.FACING rotation branch no longer applies). submitMovingBlock only draws
            // RenderShape.MODEL blocks, matching vanilla FallingBlockRenderer.
            if (blockstate.getRenderShape() == RenderShape.MODEL) {
                poseStack.pushPose();
                poseStack.translate(-0.5D, -0.5D, -0.5D);
                poseStack.translate(data.getOffset().getX(), data.getOffset().getY(), data.getOffset().getZ());
                MovingBlockRenderState movingBlock = new MovingBlockRenderState();
                BlockPos pos = entity.blockPosition();
                movingBlock.randomSeedPos = pos;
                movingBlock.blockPos = pos;
                movingBlock.blockState = blockstate;
                if (level != null) {
                    movingBlock.biome = level.getBiome(pos);
                    movingBlock.cardinalLighting = level.cardinalLighting();
                    movingBlock.lightEngine = level.getLightEngine();
                }
                submitNodeCollector.submitMovingBlock(poseStack, movingBlock, state.outlineColor);
                poseStack.popPose();
            }
        }
        poseStack.popPose();
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
