package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.ThrownWasteDrumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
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
        // TODO(26.2-render): re-implement the thrown waste-drum block render via the submit pipeline (deferred).
        //  Original 1.21.1 render() drew the ACBlockRegistry.WASTE_DRUM block model as an entity, animated by
        //  progress = (entity.getOnGroundFor() + partialTicks) / ThrownWasteDrumEntity.MAX_TIME (returns early once
        //  progress > 1). With ageInTicks = tickCount + partialTicks and expandScale = 1 + sin(progress^2 * PI)*0.5:
        //    - outer push: scale (1, 1 - progress*0.03, 1)                       (slow vertical squash)
        //    - inner push: scale (expandScale, expandScale - progress*0.3, expandScale), translate(0, 0.5, 0)
        //    - if entity.onGround(): mulPose Axis.XP by 90                        (lie flat)
        //      else: mulPose Axis.YN by (lerp(partialTicks, yRotO, getYRot()) - 90), then Axis.ZP by ageInTicks*25
        //             (tumble while airborne)
        //    - translate(-0.5, -0.5, -0.5) to centre the block on the entity origin.
        //    - looked up BakedModel via Minecraft.getBlockRenderer().getBlockModel(state) and, for every
        //      RenderType the model reported (bakedmodel.getRenderTypes(state, RandomSource.create(42),
        //      ModelData.EMPTY)), delegated to NuclearBombRenderer.renderModel(...) via NeoForge
        //      RenderTypeHelper.getEntityRenderType(rt, false) with a per-progress RGB tint
        //      (r = 1 - progress*0.5, g = 1 + progress, b = 1 - progress) at lightIn / NO_OVERLAY.
        //  This is the same block-in-entity case as NuclearBombRenderer / MovingMetalBlockRenderer /
        //  CrushedBlockRenderer: the 1.21.1 path (BakedModel.getRenderTypes/getQuads + VertexConsumer.putBulkData +
        //  NeoForge RenderTypeHelper.getEntityRenderType, and the now-removed NuclearBombRenderer.renderModel helper
        //  it called) was removed in 26.2, and the new block-model submit path is not yet wired for these renderers.
        //  A custom render state must also carry onGround/progress/yRot. Left as a compiling stub, consistent with
        //  its sibling block renderers, until the 26.2 block-submit helper is available.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    // TODO(26.2-render): EntityRenderer#getTextureLocation was removed in 26.2; texture is now bound via the
    //   render type passed to the SubmitNodeCollector. Kept as a plain helper for the eventual render pass.
    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
