package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SeaPigModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.living.SeaPigEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;

import javax.annotation.Nullable;

public class SeaPigRenderer extends MobRenderer<SeaPigEntity, SeaPigRenderer.RenderState, SeaPigModel> implements CustomBookEntityRenderer {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sea_pig.png");
    private static final Identifier TEXTURE_INNARDS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sea_pig_innards.png");
    private boolean sepia = false;

    public SeaPigRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new SeaPigModel(), 0.4F);
        this.addLayer(new LayerOutside());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    /**
     * The swallowed item has to be resolved here: {@code ItemInHandRenderer} is gone from
     * {@code EntityRendererProvider.Context} in 26.2 and its replacement ({@code ItemModelResolver} ->
     * {@code ItemStackRenderState}) needs the entity and its level, neither of which {@code submit} sees.
     * {@code updateForLiving} reproduces the old {@code ItemInHandRenderer.renderItem} call exactly, down to its
     * {@code entity.getId() + displayContext.ordinal()} model seed.
     */
    @Override
    public void extractRenderState(SeaPigEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.digesting = entity.isDigesting();
        state.digestProgress = entity.getDigestProgress(partialTicks);
        if (state.digesting) {
            this.itemModelResolver.updateForLiving(state.digestedItem, entity.getItemInHand(InteractionHand.MAIN_HAND),
                    ItemDisplayContext.GROUND, entity);
        } else {
            state.digestedItem.clear();
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE_INNARDS;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return sepia ? ACRenderTypes.getBookWidget(TEXTURE_INNARDS, true)
                : super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
    }

    boolean isSepia() {
        return this.sepia;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    public static class RenderState extends LivingEntityRenderState {
        public final ItemStackRenderState digestedItem = new ItemStackRenderState();
        public boolean digesting;
        public float digestProgress;
    }

    class LayerOutside extends RenderLayer<RenderState, SeaPigModel> {

        public LayerOutside() {
            super(SeaPigRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            SeaPigModel model = this.getParentModel();
            if (state.digesting) {
                float progress = state.digestProgress;
                float invProgress = 1F - progress;
                poseStack.pushPose();
                // translateToBody reads the model's live pose, but this transform is captured into the pose stack
                // NOW rather than deferred, and super.submit posed the model for this sea pig immediately before
                // running the layers -- so it is already the right pose.
                model.translateToBody(poseStack);
                poseStack.translate(0F, 0.25F - invProgress * 0.1F, -0.5F + progress * 0.2F);
                poseStack.scale(invProgress, invProgress, invProgress);
                poseStack.mulPose(Axis.XN.rotationDegrees(200F));
                poseStack.mulPose(Axis.ZN.rotationDegrees((float) (Math.sin(progress * 15) * 4F)));
                state.digestedItem.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
            }
            // The translucent outer body. submitCustomGeometry DEFERS the draw and the parent model is one instance
            // shared by every sea pig on screen, so it is re-posed inside the deferred lambda -- exactly what
            // submitModel does for vanilla models.
            RenderType outsideType = SeaPigRenderer.this.sepia ? ACRenderTypes.getBookWidget(TEXTURE, true)
                    : RenderTypes.entityTranslucent(TEXTURE);
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, outsideType, model, state, lightCoords, -1,
                    () -> model.setupAnim(state), null);
        }
    }

}
