package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.SpinningPeppermintEntity;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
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

public class SpinningPeppermintRenderer extends EntityRenderer<SpinningPeppermintEntity, EntityRenderState> {

    public SpinningPeppermintRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Preserve the purple-witch post effect trigger (fires every frame regardless of the source entity).
        PostEffectRegistry.renderEffectForNextTick(ClientProxy.PURPLE_WITCH_SHADER);

        SpinningPeppermintEntity entity = ACEntityRenderHelper.source(state, SpinningPeppermintEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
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

        // TODO(26.2-render, DEFERRED): submit entity.peppermintRenderStack's ItemStack baked-model quads.
        // The 1.21.1 original resolved the stack's BakedModel (Minecraft.getItemRenderer().getModel(...)) and,
        // for every render type it reported, drew getQuads(...) into Sheets.translucentItemSheet() via
        // VertexConsumer.putBulkData at the block light, then re-drew the same model once more into
        // ACRenderTypes.getPurpleWitch(TextureAtlas.LOCATION_BLOCKS) as a full-red-hurt-overlay pass:
        //   int redOverlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(true));
        // That BakedModel.getQuads / putBulkData path was removed in 26.2 in favour of the ItemModelResolver /
        // ItemStackRenderState submit pipeline, which is not reachable through ACEntityRenderHelper.submit
        // (that helper only re-renders Citadel BasicEntityModel geometry, not an item model). This mirrors the
        // DesolateDaggerRenderer item-in-entity draw, which is likewise stubbed pending that pipeline. The
        // transform above is complete; only the two quad-submission passes (translucent item sheet + purple
        // witch overlay) remain once an item-model submit path exists. ACRenderTypes.getPurpleWitch is also
        // still a stub in 26.2, so the overlay pass depends on that being wired up too.

        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
