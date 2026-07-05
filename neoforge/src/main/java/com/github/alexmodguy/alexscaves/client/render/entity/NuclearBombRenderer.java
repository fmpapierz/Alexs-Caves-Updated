package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.NuclearBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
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
        // TODO(26.2-render): re-implement nuclear-bomb block render via the submit pipeline (deferred).
        //  Original 1.21.1 render() drew the ACBlockRegistry.NUCLEAR_BOMB block model as an entity, animated by
        //  progress = (entity.getTime() + partialTicks) / NuclearBombEntity.MAX_TIME:
        //    - mulPose Axis.YP by cos(tickCount*3.25)*1.2*progress*PI   (wobble)
        //    - scale (1+progress*0.03, 1, 1+progress*0.03)              (slow horizontal swell)
        //    - inner push: scale by expandScale = 1 + sin(progress^2 * PI)*0.5 horizontally,
        //      (expandScale - progress*0.3) vertically, then translate(-0.5,0,-0.5) to centre the block.
        //    - looked up BakedModel via Minecraft.getBlockRenderer().getBlockModel(state) and, for every
        //      RenderType the model reported, drew its BakedQuads with a per-progress RGB tint
        //      (r=1-progress*0.5, g=1+progress, b=1-progress) at full-bright light 240 / NO_OVERLAY.
        //  This is the same block-in-entity case as CrushedBlockRenderer / MovingMetalBlockRenderer: the
        //  1.21.1 path (BakedModel.getRenderTypes/getQuads + VertexConsumer.putBulkData + NeoForge
        //  RenderTypeHelper.getEntityRenderType) was removed in 26.2, and the new block-model submit path is
        //  not yet wired for these renderers. Left as a compiling stub, consistent with its sibling block
        //  renderers, until the 26.2 block-submit helper is available.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
