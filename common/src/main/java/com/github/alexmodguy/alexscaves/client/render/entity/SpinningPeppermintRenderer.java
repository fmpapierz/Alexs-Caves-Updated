package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.SpinningPeppermintEntity;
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

public class SpinningPeppermintRenderer extends EntityRenderer<SpinningPeppermintEntity, EntityRenderState> {

    private final ItemModelResolver itemModelResolver;

    public SpinningPeppermintRenderer(EntityRendererProvider.Context context) {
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
        SpinningPeppermintEntity entity = ACEntityRenderHelper.source(state, SpinningPeppermintEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();

        // Original 1.21.1 transform math (git 9cf97b2) — preserved verbatim. Grows the peppermint in on
        // spawn/despawn, then either lays it straight (aligned to yaw/pitch with an idle sway and a spin about
        // Z) or tumbles it (perpendicular spin plus sinusoidal wobble), finally centering the baked item model.
        float ageInTicks = partialTicks + entity.tickCount;
        float despawnsIn = entity.getDespawnTime(partialTicks);
        float minAge = Math.min(1F, Math.min(ageInTicks, despawnsIn) / 10F);
        poseStack.pushPose();
        poseStack.scale(minAge, minAge, minAge);
        poseStack.translate(0.0D, 0.5D, 0.0D);
        if (entity.isStraight()) {
            poseStack.mulPose(Axis.YN.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) + 90.0F));
            poseStack.mulPose(Axis.ZN.rotationDegrees((float) (Mth.lerp(partialTicks, entity.xRotO, entity.getXRot()) + 5F * Math.sin(ageInTicks * 0.2F))));
            poseStack.mulPose(Axis.ZP.rotationDegrees(ageInTicks * -4.0F * entity.getSpinSpeed()));
            poseStack.translate(0.0D, 0.0D, -0.25);
        } else {
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.mulPose(Axis.ZP.rotationDegrees(ageInTicks * -4.0F * entity.getSpinSpeed()));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.sin(ageInTicks * 0.8F) * 8));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.cos(ageInTicks * 0.8F) * 8));
        }
        poseStack.translate(-0.5D, -0.5D, -0.5D);

        // 26.2 item-model submit path (replaces the removed BakedModel.getQuads / putBulkData draw). Resolve the
        // peppermint stack's model into an ItemStackRenderState and submit it as a GROUND-context item, matching
        // vanilla ItemEntityRenderer. The entity is a non-living Entity (an ItemOwner), so it is passed as the
        // owner and its id seeds the model resolve, mirroring ItemModelResolver.updateForNonLiving.
        ItemStackRenderState renderState = new ItemStackRenderState();
        this.itemModelResolver.updateForTopItem(renderState, entity.peppermintRenderStack, ItemDisplayContext.GROUND,
                entity.level(), entity, entity.getId());
        // The 1.21.1 primary pass drew with the red overlay UNCONDITIONALLY -- that constant red flash is what
        // makes a thrown peppermint read as hot, and the port had replaced it with NO_OVERLAY.
        renderState.submit(poseStack, submitNodeCollector, state.lightCoords,
                OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(true)), state.outlineColor);

        // NOTE(26.2-render): the original then drew the SAME model a second time through
        // ACRenderTypes.getPurpleWitch(TextureAtlas.LOCATION_BLOCKS) as an aura pass. getPurpleWitch is a real,
        // working render type now (it is what the sugar staff hex draws with), so the blocker is no longer the
        // type -- it is that ItemStackRenderState#submit draws with the ITEM's own render types and offers no
        // hook to re-draw it with one of ours. Doing it means resolving the item model's quads and emitting them
        // through submitCustomGeometry, the same shape as ACEntityRenderHelper.submitBlockTinted does for a
        // block. Worth doing; not done here.
        //
        // Because of that, this renderer is the ONE former PostEffectRegistry caller with nothing to draw into
        // the purple-witch target. Its old unconditional renderEffectForNextTick call was dropped with the rest:
        // ACPostTarget skips the composite in any frame nothing was submitted, so arming it here would only have
        // blurred an empty buffer.

        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
