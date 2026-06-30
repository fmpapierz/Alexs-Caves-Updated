package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TephraModel;
import com.github.alexmodguy.alexscaves.server.entity.item.TephraEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class TephraRenderer extends EntityRenderer<TephraEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tephra.png");
    private static final TephraModel MODEL = new TephraModel();
    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/teletor_trail.png");

    public TephraRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        // TODO(26.2-render): draw the Tephra body (scaled by entity.getLerpedScale) with TephraModel using
        //   RenderTypes.entityCutout(TEXTURE) plus an emissive glow pass (ACRenderTypes.getEyesAlphaEnabled(TEXTURE),
        //   alpha = scale / max(maxScale, 1)). The old code used MODEL.setupAnim(entity,...) + MODEL.renderToBuffer(...),
        //   both replaced by the render-state + SubmitNodeCollector model-submission pipeline in 26.2.
        //   A custom Tephra render state is needed to carry the lerped scale / glow amount.
    }

    // TODO(26.2-render): EntityRenderer#getTextureLocation was removed in 26.2; texture is now bound via the
    //   render type passed to the SubmitNodeCollector. Kept as a plain helper for the eventual render pass.
    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
