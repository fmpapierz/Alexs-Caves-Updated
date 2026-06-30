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
        super.submit(state, poseStack, submitNodeCollector, camera);
        // TODO(26.2-render): render the WASTE_DRUM block model as a thrown, expanding/squashing entity.
        //   Original logic (1.21.1) computed an "onGroundFor" progress to scale/squash and spin the drum, then
        //   iterated bakedModel.getRenderTypes(state, RandomSource.create(42), ModelData.EMPTY) and called
        //   NuclearBombRenderer.renderModel(...) via RenderTypeHelper.getEntityRenderType(rt, false).
        //   In 26.2 block-model entity drawing moves to the render-state + SubmitNodeCollector pipeline; a custom
        //   render state must carry onGround/progress/yRot. Stubbed for compile-first.
    }

    // TODO(26.2-render): EntityRenderer#getTextureLocation was removed in 26.2; texture is now bound via the
    //   render type passed to the SubmitNodeCollector. Kept as a plain helper for the eventual render pass.
    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
