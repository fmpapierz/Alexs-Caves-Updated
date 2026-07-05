package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.TephraModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.TephraEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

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
        TephraEntity entity = ACEntityRenderHelper.source(state, TephraEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        float scale = entity.getLerpedScale(partialTicks) == 0 ? 1.0F : entity.getLerpedScale(partialTicks);
        float glowAmount = scale / Math.max(entity.getMaxScale(), 1.0F);
        poseStack.pushPose();
        poseStack.translate(0, 0.25F, 0F);
        poseStack.scale(scale, scale, scale);
        MODEL.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F);
        // Body pass. Original used entityCutoutNoCull (no such type in 26.2) -> entityCutout.
        // TODO(26.2-render): LevelRenderer#getLightColor was removed; using full-bright (240) for the body light.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                240, OverlayTexture.NO_OVERLAY, -1);
        // Emissive glow pass (alpha = glowAmount).
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE), MODEL,
                240, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(glowAmount, 1.0F, 1.0F, 1.0F));
        poseStack.popPose();
    }

    // TODO(26.2-render): EntityRenderer#getTextureLocation was removed in 26.2; texture is now bound via the
    //   render type passed to the SubmitNodeCollector. Kept as a plain helper for the eventual render pass.
    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
