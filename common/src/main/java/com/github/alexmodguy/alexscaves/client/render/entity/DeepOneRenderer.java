package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DeepOneModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.DeepOneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.SwingAnimationType;

import javax.annotation.Nullable;

public class DeepOneRenderer extends MobRenderer<DeepOneEntity, DeepOneRenderer.RenderState, DeepOneModel> implements CustomBookEntityRenderer{
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/deep_one_glow.png");

    private boolean sepia;
    public DeepOneRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new DeepOneModel(), 0.45F);
        this.addLayer(new LayerGlow());
        this.addLayer(new DeepOneItemInHandLayer<>(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(DeepOneEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // MobRenderer does not fill the held-item halves of an ArmedEntityRenderState (only HumanoidMobRenderer
        // does), so the deep one's own extract has to, or DeepOneItemInHandLayer would find both hands empty.
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        state.summoned = entity.isSummoned();
        state.summonProgress = entity.getSummonProgress(partialTicks);
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
        if (state.summoned) {
            matrixStackIn.translate(0, (state.boundingBoxHeight + 1F) * (1F - state.summonProgress), 0);
        }
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean normal, boolean translucent, boolean outline) {
        return sepia ? ACRenderTypes.getBookWidget(TEXTURE, true) : super.getRenderType(state, normal, translucent, outline);
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends ArmedEntityRenderState {
        /** DeepOneBaseEntity#isSummoned() — conch-summoned deep ones rise out of the floor. */
        public boolean summoned;
        /** DeepOneBaseEntity#getSummonProgress(partialTick): 0 while still buried, 1 once fully risen. */
        public float summonProgress;
    }

    class LayerGlow extends RenderLayer<RenderState, DeepOneModel> {

        public LayerGlow() {
            super(DeepOneRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            if (!state.isInvisible) {
                float alpha = 1.0F;
                // Full-bright 240 is the original's own constant here, not a 26.2 stand-in for lost lighting.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                        sepia ? ACRenderTypes.getBookWidget(TEXTURE_GLOW, true) : ACRenderTypes.getGhostly(TEXTURE_GLOW),
                        this.getParentModel(), state, 240, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
            }
        }
    }

    /**
     * Stand-in for vanilla's {@link net.minecraft.client.renderer.entity.layers.ItemInHandLayer}, which no AC
     * mob can use: it is declared {@code <S extends ArmedEntityRenderState, M extends EntityModel<S> &
     * ArmedModel<S>>}, an <em>invariant</em> model bound, while every Citadel model in this mod is typed on
     * plain {@link LivingEntityRenderState} (its {@code setupAnim} takes the base state and reads the source
     * entity off it). A model typed on {@code LivingEntityRenderState} can therefore never satisfy
     * {@code EntityModel<S>} for the {@code ArmedEntityRenderState} subclass the layer also demands.
     *
     * <p>This is the same layer with the two bounds relaxed to {@code EntityModel<? super S>} and
     * {@code ArmedModel<LivingEntityRenderState>}. The body is vanilla's, minus the baby offsets (deep ones
     * have no baby form) and minus the {@code ticksUsingItem} arm-pose branch (dead here: the base
     * {@code ArmedEntityRenderState#ticksUsingItem} returns 0 and only the player state overrides it). The
     * remaining offsets — (1, 2, -10)/16 — are both vanilla 26.2's non-baby offsets and the exact translate the
     * 1.21.1 {@code ItemInHandLayer} used, so the held stack sits where it did before the port.</p>
     *
     * <p>Shared by all three deep-one renderers; it is generic rather than an inner class for that reason.</p>
     */
    public static class DeepOneItemInHandLayer<S extends ArmedEntityRenderState, M extends EntityModel<? super S> & ArmedModel<LivingEntityRenderState>> extends RenderLayer<S, M> {

        public DeepOneItemInHandLayer(RenderLayerParent<S, M> renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state, float yRot, float xRot) {
            this.submitArmWithItem(state, state.rightHandItemState, HumanoidArm.RIGHT, poseStack, submitNodeCollector, lightCoords);
            this.submitArmWithItem(state, state.leftHandItemState, HumanoidArm.LEFT, poseStack, submitNodeCollector, lightCoords);
        }

        private void submitArmWithItem(S state, ItemStackRenderState item, HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords) {
            if (!item.isEmpty()) {
                poseStack.pushPose();
                this.getParentModel().translateToHand(state, arm, poseStack);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                boolean leftHand = arm == HumanoidArm.LEFT;
                poseStack.translate((leftHand ? -1 : 1) * 1.0F / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F);
                if (state.attackTime > 0.0F && state.attackArm == arm && state.swingAnimationType == SwingAnimationType.STAB) {
                    SpearAnimations.thirdPersonAttackItem(state, poseStack);
                }
                // The item is a vanilla ItemStackRenderState, not a Citadel model, so it submits itself — no
                // ACEntityRenderHelper detour needed.
                item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
            }
        }
    }
}
