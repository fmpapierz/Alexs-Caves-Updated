package com.github.alexmodguy.alexscaves.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;

/**
 * Stand-in for vanilla's {@link net.minecraft.client.renderer.entity.layers.ItemInHandLayer}, which no AC mob
 * can use. Vanilla declares it {@code <S extends ArmedEntityRenderState, M extends EntityModel<S> &
 * ArmedModel<S>>} — an <em>invariant</em> model bound — while every Citadel model in this mod is an
 * {@code AdvancedEntityModel<LivingEntityRenderState>} (its {@code setupAnim} takes the base state and reads
 * the source entity off it). A model typed on {@link LivingEntityRenderState} can therefore never satisfy
 * {@code EntityModel<S>} for the {@code ArmedEntityRenderState} subclass the layer also demands, so the whole
 * layer is unreachable from this mod.
 *
 * <p>This is that layer with the two bounds relaxed to {@code EntityModel<? super S>} and
 * {@code ArmedModel<LivingEntityRenderState>}, which every AC renderer's own state/model pair does satisfy.
 * The body is vanilla's, minus the {@code ticksUsingItem} arm-pose branch: the base
 * {@link ArmedEntityRenderState#ticksUsingItem} returns 0 and only {@code PlayerRenderState} overrides it, so
 * that branch is dead for a mob. The baby offsets are kept — the gummy bear is an {@code Animal} and does have
 * a baby form.</p>
 *
 * <p>A renderer that posed the held item itself pre-26.2 (it extended {@code ItemInHandLayer} and replaced
 * {@code renderArmWithItem} outright) subclasses this and overrides {@link #applyHandTransform} with the
 * original maths; the two-hand dispatch, the empty check and the submit stay here.</p>
 */
public class ACItemInHandLayer<S extends ArmedEntityRenderState, M extends EntityModel<? super S> & ArmedModel<LivingEntityRenderState>> extends RenderLayer<S, M> {

    public ACItemInHandLayer(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state, float yRot, float xRot) {
        this.submitArmWithItem(state, state.rightHandItemState, state.rightHandItemStack, HumanoidArm.RIGHT, poseStack, submitNodeCollector, lightCoords);
        this.submitArmWithItem(state, state.leftHandItemState, state.leftHandItemStack, HumanoidArm.LEFT, poseStack, submitNodeCollector, lightCoords);
    }

    protected void submitArmWithItem(S state, ItemStackRenderState item, ItemStack itemStack, HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords) {
        if (!item.isEmpty()) {
            poseStack.pushPose();
            this.applyHandTransform(state, itemStack, arm, poseStack);
            // The item is a vanilla ItemStackRenderState, not a Citadel model, so it submits itself — no
            // ACEntityRenderHelper detour needed.
            item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }

    /**
     * Moves the pose stack from the model origin to where the held stack should be drawn. This is vanilla's
     * hand transform; the (1, 2, -10)/16 non-baby offsets are also the exact translate the 1.21.1
     * {@code ItemInHandLayer} used, so a mob that used the vanilla layer before the port holds its item exactly
     * where it did. Override to replace it wholesale — subclasses are not expected to call {@code super}.
     */
    protected void applyHandTransform(S state, ItemStack itemStack, HumanoidArm arm, PoseStack poseStack) {
        this.getParentModel().translateToHand(state, arm, poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        boolean leftHand = arm == HumanoidArm.LEFT;
        boolean babyOffset = state.isBaby && state.entityType != EntityTypes.ARMOR_STAND;
        float offsetX = babyOffset ? 0.0F : 1.0F;
        float offsetY = babyOffset ? 1.0F : 2.0F;
        float offsetZ = babyOffset ? -4.5F : -10.0F;
        poseStack.translate((leftHand ? -1 : 1) * offsetX / 16.0F, offsetY / 16.0F, offsetZ / 16.0F);
        if (state.attackTime > 0.0F && state.attackArm == arm && state.swingAnimationType == SwingAnimationType.STAB) {
            SpearAnimations.thirdPersonAttackItem(state, poseStack);
        }
    }
}
