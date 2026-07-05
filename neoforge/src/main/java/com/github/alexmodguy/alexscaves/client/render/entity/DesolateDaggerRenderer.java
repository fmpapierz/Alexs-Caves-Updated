package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.DesolateDaggerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class DesolateDaggerRenderer extends EntityRenderer<DesolateDaggerEntity, EntityRenderState> {

    public DesolateDaggerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        DesolateDaggerEntity entity = ACEntityRenderHelper.source(state, DesolateDaggerEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();

        // Original 1.21.1 transform math (git 9cf97b2) — preserved verbatim. This animates the stab
        // offset, orients the dagger by entity yaw/pitch plus a 45deg bias and a small idle sway, then
        // slides it out by the interpolated stab distance.
        float ageInTicks = partialTicks + entity.tickCount;
        double stab = Math.max(entity.getStab(partialTicks), Math.sin(ageInTicks * 0.1F) * 0.2F);
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.5D, 0.0D);
        poseStack.mulPose(Axis.YN.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) + 90.0F));
        poseStack.mulPose(Axis.ZN.rotationDegrees((float) (Mth.lerp(partialTicks, entity.xRotO, entity.getXRot()) + 5F * Math.sin(ageInTicks * 0.2F))));
        poseStack.mulPose(Axis.ZN.rotationDegrees(45));
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        poseStack.translate(stab, stab + Math.cos(ageInTicks * 0.1F) * 0.2F, 0);

        // TODO(26.2-render, DEFERRED): submit the dagger's ItemStack baked-model quads.
        // The 1.21.1 original resolved entity.daggerRenderStack's BakedModel and drew its getQuads(...)
        // into Sheets.translucentItemSheet() via VertexConsumer.putBulkData at light 240, applying:
        //   float startAlpha = ageInTicks < 3 ? 0 : (ageInTicks - 3) / 6F;
        //   float alpha      = (float) Math.min(0.6F + stab, Math.min(1F, startAlpha));   // fade-in + stab boost
        //   int   redOverlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(true)); // full red hurt overlay
        // That BakedModel.getQuads / putBulkData path was replaced in 26.2 by the ItemModelResolver /
        // ItemStackRenderState submit pipeline, which is not reachable through ACEntityRenderHelper.submit
        // (that helper only re-renders Citadel BasicEntityModel geometry, not an item model). The codebase's
        // other item-in-entity draws (e.g. SeaPigRenderer's swallowed item) are likewise still stubbed
        // pending that pipeline. The transform above is complete; only the quad submission remains once an
        // item-model submit path exists.

        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
