package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.ThrownWasteDrumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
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
        // NOTE(26.2-render): the heat-up tint is LOST and cannot be expressed here. The 1.21.1 renderer walked
        // the drum's BakedModel quads itself and multiplied each by (r = 1 - progress * 0.5, g = 1 + progress,
        // b = 1 - progress, each clamped to 0..1), reddening the drum as it swelled. 26.2 deleted
        // BlockRenderDispatcher; a block-carrying entity renderer goes through
        // SubmitNodeCollector#submitMovingBlock, whose only colour argument is the OUTLINE colour --
        // MovingBlockFeatureRenderer takes each quad's colour from the block lighter and never multiplies in a
        // base tint. The sibling path, submitBlockModel, hard-codes its base tintColor to -1 inside
        // SubmitNodeCollection and its int[] tintLayers only reach quads with a tintIndex, which this model has
        // none of. Restoring the tint means hand-rolling a ModelBlockRenderer + BlockQuadOutput draw inside
        // submitCustomGeometry and recolouring each QuadInstance vertex; that belongs in
        // ACEntityRenderHelper.submitBlock, which is outside this file. The drum draws untinted until then.
        ACEntityRenderHelper.submitBlock(submitNodeCollector, poseStack, ACBlockRegistry.WASTE_DRUM.get().defaultBlockState(), entity, state.outlineColor);
        poseStack.popPose();
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
