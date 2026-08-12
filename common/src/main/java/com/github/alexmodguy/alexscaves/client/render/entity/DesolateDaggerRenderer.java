package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.DesolateDaggerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

public class DesolateDaggerRenderer extends EntityRenderer<DesolateDaggerEntity, EntityRenderState> {

    private final ItemModelResolver itemModelResolver;

    public DesolateDaggerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        DesolateDaggerEntity entity = ACEntityRenderHelper.source(state, DesolateDaggerEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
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

        // 26.2 item-model submit pipeline (replaces the 1.21.1 BakedModel.getQuads / VertexConsumer.putBulkData
        // path). Resolve entity.daggerRenderStack into an ItemStackRenderState via ItemModelResolver, then submit.
        // The dagger entity extends Entity (not an ItemOwner), so the owner argument is null; the entity id is a
        // stable per-entity seed. Rendered at GROUND display context (matching the thrown/dropped item look).
        //
        // NOTE (cosmetic-only loss): the 1.21.1 original applied a per-vertex alpha fade-in
        //   float startAlpha = ageInTicks < 3 ? 0 : (ageInTicks - 3) / 6F;
        //   float alpha      = (float) Math.min(0.6F + stab, Math.min(1F, startAlpha));
        // plus a full-red hurt OverlayTexture, both fed straight into putBulkData. The 26.2 submit API
        // (ItemStackRenderState#submit) exposes only lightCoords / overlayCoords / outlineColor and no
        // per-vertex RGBA tint, so the appear-fade and red-flash tint are not reproducible through this path.
        // Geometry, orientation and stab animation are exact; only that translucent tint is dropped.
        ItemStackRenderState renderState = new ItemStackRenderState();
        this.itemModelResolver.updateForTopItem(renderState, entity.daggerRenderStack, ItemDisplayContext.GROUND,
                entity.level(), null, entity.getId());
        if (!renderState.isEmpty()) {
            renderState.submit(poseStack, submitNodeCollector, 240, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }

        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
