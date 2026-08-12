package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.VallumraptorModel;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.VallumraptorEntity;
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
import net.minecraft.world.item.ItemDisplayContext;

import javax.annotation.Nullable;

public class VallumraptorRenderer extends MobRenderer<VallumraptorEntity, VallumraptorRenderer.RenderState, VallumraptorModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor.png");
    private static final Identifier TEXTURE_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_elder.png");
    private static final Identifier TEXTURE_ALAN = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_alan.png");
    private static final Identifier TEXTURE_ALAN_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_alan_elder.png");
    private static final Identifier TEXTURE_RETRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_retro.png");
    private static final Identifier TEXTURE_RETRO_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_retro_elder.png");

    private static final Identifier TEXTURE_TECTONIC = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_tectonic.png");
    private static final Identifier TEXTURE_TECTONIC_ELDER = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/vallumraptor_tectonic_elder.png");

    public VallumraptorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new VallumraptorModel(), 0.3F);
        this.addLayer(new ItemLayer());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(VallumraptorEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        boolean elder = entity.isElder();
        state.elder = elder;
        if (entity.hasCustomName() && "alan".equalsIgnoreCase(entity.getName().getString())) {
            state.texture = elder ? TEXTURE_ALAN_ELDER : TEXTURE_ALAN;
        } else if (entity.getAltSkin() == 1) {
            state.texture = elder ? TEXTURE_RETRO_ELDER : TEXTURE_RETRO;
        } else if (entity.getAltSkin() == 2) {
            state.texture = elder ? TEXTURE_TECTONIC_ELDER : TEXTURE_TECTONIC;
        } else {
            state.texture = elder ? TEXTURE_ELDER : TEXTURE;
        }
        // The 1.21.1 original read the hide progress twice with different arguments: interpolated in scale(...)
        // for the alpha, and at a full tick in getRenderType(...) for the translucency test. Both are kept.
        state.hideProgress = entity.getHideProgress(partialTicks);
        state.hideProgressFullTick = entity.getHideProgress(1.0F);
        state.leftHanded = entity.isLeftHanded();
        // updateForLiving clears the render state and no-ops for an empty stack, so the layer only has to test
        // isEmpty(). GROUND is the display context the original passed to ItemInHandRenderer.renderItem.
        this.itemModelResolver.updateForLiving(state.mainHandItem, entity.getMainHandItem(), ItemDisplayContext.GROUND, entity);
    }

    @Override
    protected void scale(RenderState state, PoseStack poseStack) {
        if (state.elder) {
            poseStack.scale(1.1F, 1.1F, 1.1F);
        }
    }

    /**
     * The hide-progress fade. The 1.21.1 original did this with {@code VallumraptorModel#setAlpha}, which cannot
     * be used here: that field is only read by the model's legacy 8-arg {@code renderToBuffer}, and even if it
     * were live, the Citadel model draw is deferred by {@code submitCustomGeometry}, so a field set on the shared
     * model during {@code scale} would be read back with the LAST raptor's value. The 26.2 equivalent is the
     * per-state model tint, which {@code LivingEntityRenderer#submit} multiplies into the colour handed to the
     * model at draw time.
     */
    @Override
    protected int getModelTint(RenderState state) {
        float alpha = 1.0F - 0.9F * state.hideProgress;
        return ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return state.texture;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        if (state.hideProgressFullTick > 0.0F) {
            return RenderTypes.entityTranslucent(this.getTextureLocation(state));
        } else {
            return super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
        }
    }

    public static class RenderState extends LivingEntityRenderState {
        public Identifier texture = TEXTURE;
        public boolean elder;
        public float hideProgress;
        public float hideProgressFullTick;
        public boolean leftHanded;
        public final ItemStackRenderState mainHandItem = new ItemStackRenderState();
    }

    class ItemLayer extends RenderLayer<RenderState, VallumraptorModel> {

        public ItemLayer() {
            super(VallumraptorRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            ItemStackRenderState itemState = state.mainHandItem;
            if (!itemState.isEmpty()) {
                boolean left = state.leftHanded;
                poseStack.pushPose();
                if (state.isBaby) {
                    poseStack.scale(0.5F, 0.5F, 0.5F);
                    poseStack.translate(0.0F, 1.5F, 0.0F);
                }
                poseStack.pushPose();
                // The model is already posed for this entity: LivingEntityRenderer#submit calls setupAnim on it
                // immediately before the layer loop, and translateToHand reads the posed boxes synchronously.
                getParentModel().translateToHand(poseStack, left);
                if (state.isBaby) {
                    poseStack.translate(0.0F, 0.1F, -0.6F);
                }
                poseStack.translate(left ? -0.2F : 0.2F, 0.2F, -0.3F);
                poseStack.mulPose(Axis.XP.rotationDegrees(180));
                poseStack.mulPose(Axis.ZP.rotationDegrees(-10));
                itemState.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
                poseStack.popPose();
            }
        }
    }
}
