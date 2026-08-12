package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.NuclearBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

public class NuclearBombRenderer extends EntityRenderer<NuclearBombEntity, EntityRenderState> {

    public NuclearBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        NuclearBombEntity entity = ACEntityRenderHelper.source(state, NuclearBombEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        float progress = (entity.getTime() + partialTicks) / NuclearBombEntity.MAX_TIME;
        float expandScale = 1F + (float) Math.sin(progress * progress * Math.PI) * 0.5F;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees((float) (Math.cos((double) entity.tickCount * 3.25D) * 1.2F * progress * Math.PI)));
        poseStack.scale(1F + progress * 0.03F, 1, 1F + progress * 0.03F);
        poseStack.pushPose();
        poseStack.scale(expandScale, expandScale - progress * 0.3F, expandScale);
        poseStack.translate(-0.5D, 0.0D, -0.5D);
        // NOTE(26.2-render): the heat-up tint AND the full-bright light are LOST and cannot be expressed here.
        // The 1.21.1 renderer walked the bomb's BakedModel quads itself, drawing them at a hard-coded light of
        // 240 and multiplying each by (r = 1 - progress * 0.5, g = 1 + progress, b = 1 - progress, each clamped
        // to 0..1), so the bomb visibly glowed red as it armed. 26.2 deleted BlockRenderDispatcher; a
        // block-carrying entity renderer goes through SubmitNodeCollector#submitMovingBlock, which takes
        // neither a tint nor a light: its only colour argument is the OUTLINE colour, and
        // MovingBlockFeatureRenderer derives every quad's colour and light from the MovingBlockRenderState's
        // own light engine at the entity's block position. The sibling path, submitBlockModel, does take a
        // light but hard-codes its base tintColor to -1 inside SubmitNodeCollection, and its int[] tintLayers
        // only reach quads carrying a tintIndex, which this model has none of. Restoring either means
        // hand-rolling a ModelBlockRenderer + BlockQuadOutput draw inside submitCustomGeometry and rewriting
        // each QuadInstance's per-vertex colour and light; that belongs in ACEntityRenderHelper.submitBlock,
        // which is outside this file. The bomb draws untinted and world-lit until then.
        ACEntityRenderHelper.submitBlock(submitNodeCollector, poseStack, ACBlockRegistry.NUCLEAR_BOMB.get().defaultBlockState(), entity, state.outlineColor);
        poseStack.popPose();
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
