package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.LicowitchModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.LicowitchEntity;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class LicowitchRenderer extends MobRenderer<LicowitchEntity, LicowitchRenderer.RenderState, LicowitchModel> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/licowitch.png");

    private static final LicowitchModel TELEPORTING_MODEL = new LicowitchModel();

    public LicowitchRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new LicowitchModel(), 0.5F);
        this.addLayer(new ItemLayer());
        this.addLayer(new TeleportingDoubleLayer());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(LicowitchEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // MobRenderer does not fill the held-item halves of an ArmedEntityRenderState (only HumanoidMobRenderer
        // does), so ItemLayer would find both hands empty without this.
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        state.teleportingProgress = entity.getTeleportingProgress(partialTicks);
        state.teleportingToPos = entity.getTeleportingToPos();
        state.teleportingAway = state.teleportingToPos != null
                && state.teleportingToPos.subtract(entity.getPosition(partialTicks)).length() > 0.5F;
        state.crossedArms = entity.areArmsVisuallyCrossed(partialTicks);
        float forwardsBend = 0;
        if (entity.getAnimation() == LicowitchEntity.ANIMATION_SPELL_0) {
            forwardsBend = 0.66F * ACMath.cullAnimationTick(entity.getAnimationTick(), 1, LicowitchEntity.ANIMATION_SPELL_0, partialTicks, 18, 25);
        }
        if (entity.getAnimation() == LicowitchEntity.ANIMATION_SPELL_1) {
            forwardsBend = 0.4F * ACMath.cullAnimationTick(entity.getAnimationTick(), 1, LicowitchEntity.ANIMATION_SPELL_1, partialTicks, 25, 27);
        }
        state.staffForwardsBend = forwardsBend;
        state.eatAnimationIntensity = entity.getAnimation() == LicowitchEntity.ANIMATION_EAT
                ? ACMath.cullAnimationTick(entity.getAnimationTick(), 4, LicowitchEntity.ANIMATION_EAT, partialTicks, 0)
                : 0.0F;
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        submitTeleportDestinationDouble(state, submitNodeCollector, camera);
    }

    /**
     * The second half of the teleport: the licowitch materialising at the <em>destination</em>, drawn in world
     * space rather than at her own position.
     *
     * <p>Pre-26.2 this was a whole-level batch pass: {@code render()} collected every teleporting licowitch into
     * a static set and a {@code renderEntireBatch(LevelRenderer, PoseStack, int, Camera, float)} hook drew them
     * all afterwards. Nothing in the 26.2 tree calls that hook any more (the {@code RenderLevelStageEvent}
     * plumbing that did is gone), and it no longer needs to exist: the submit pass hands every renderer a
     * {@link CameraRenderState}, so a camera-relative pose can be built right here, one entity at a time. Both
     * the set and {@code renderEntireBatch} are therefore deleted — same treatment as
     * {@code CorrodentRenderer}'s crumbling-block batch. Culling still works because {@link #shouldRender}
     * keeps a licowitch alive while she has a destination.</p>
     */
    private void submitTeleportDestinationDouble(RenderState state, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        Vec3 to = state.teleportingToPos;
        float progress = state.teleportingProgress;
        if (to == null || progress <= 0.0F) {
            return;
        }
        Vec3 cameraPos = camera.pos;
        float scale = 0.9375F;
        PoseStack poseStack = new PoseStack();
        poseStack.translate(to.x - cameraPos.x, to.y + 1.5F - cameraPos.y, to.z - cameraPos.z);
        poseStack.scale(-scale, -scale, scale);
        poseStack.mulPose(Axis.YN.rotationDegrees(180 - state.bodyRot));
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        // TELEPORTING_MODEL is one shared instance and submitCustomGeometry DEFERS the draw, so it is posed
        // inside the deferred lambda; otherwise every licowitch teleporting at once would draw the last one's
        // pose. setupAnim(state) reaches the source entity off the render state and feeds it exactly the
        // walkAnimationPos / walkAnimationSpeed / ageInTicks / yRot / xRot the old explicit call passed.
        Runnable pose = () -> TELEPORTING_MODEL.setupAnim(state);
        // Full-bright 240 is the original's own constant for this pass, not a 26.2 stand-in for lost lighting.
        // entityTranslucentCull is gone in 26.2 outside the item-entity target, so this is the no-cull variant:
        // same blend and sorting, only backface rejection is lost.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(TEXTURE),
                TELEPORTING_MODEL, 240, overlay, ColorUtil.packColor(1.0F, 1.0F - (1F - progress), 1.0F, progress), pose);
        PostEffectRegistry.renderEffectForNextTick(ClientProxy.PURPLE_WITCH_SHADER);
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getPurpleWitch(TEXTURE),
                TELEPORTING_MODEL, 240, overlay, ColorUtil.packColor(1.0F, 0.0F, 1.0F, progress), pose);
    }

    @Override
    protected void scale(RenderState state, PoseStack poseStack) {
        //witches in vanilla are scaled down for some reason
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public boolean shouldRender(LicowitchEntity entity, Frustum camera, double x, double y, double z) {
        return super.shouldRender(entity, camera, x, y, z) || entity.getTeleportingToPos() != null;
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends ArmedEntityRenderState {
        /** LicowitchEntity#getTeleportingProgress(partialTick): 0 not teleporting, 1 fully faded out. */
        public float teleportingProgress;
        /** LicowitchEntity#getTeleportingToPos(), the world position she is materialising at, or null. */
        public @Nullable Vec3 teleportingToPos;
        /** True once the destination is more than 0.5 blocks away — the gate on the ghost at her own position. */
        public boolean teleportingAway;
        /** LicowitchEntity#areArmsVisuallyCrossed(partialTick) — swaps the arm model and the item's anchor. */
        public boolean crossedArms;
        /** How far the sugar staff is thrust forwards by the two spellcasting animations, 0 when idle. */
        public float staffForwardsBend;
        /** ANIMATION_EAT intensity, 0 outside that animation — tips the held item up towards her nose. */
        public float eatAnimationIntensity;
    }

    /** The fading ghost left behind at the licowitch's own position while she teleports. */
    class TeleportingDoubleLayer extends RenderLayer<RenderState, LicowitchModel> {

        public TeleportingDoubleLayer() {
            super(LicowitchRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            float progress = state.teleportingProgress;
            if (progress > 0.0F && state.teleportingAway) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.PURPLE_WITCH_SHADER);
                LicowitchModel model = this.getParentModel();
                Identifier texture = LicowitchRenderer.this.getTextureLocation(state);
                // Shared parent model + deferred custom geometry: re-pose inside the lambda (see
                // submitTeleportDestinationDouble).
                Runnable pose = () -> model.setupAnim(state);
                // entityTranslucentCull -> the no-cull entityTranslucent; 26.2 has no culled entity-translucent
                // type outside the item-entity target buffer.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(texture),
                        model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F - progress, 1.0F, progress), pose, null);
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getPurpleWitch(texture),
                        model, state, lightCoords, ColorUtil.packColor(1.0F, 0.0F, 1.0F, progress), pose, null);
            }
        }
    }

    /**
     * The sugar staff (or anything else she picks up). Pre-26.2 this extended {@code ItemInHandLayer} and
     * replaced {@code renderArmWithItem} outright; 26.2's {@code ItemInHandLayer<S, M>} demands
     * {@code M extends EntityModel<S> & ArmedModel<S>} with an <em>invariant</em> S, which no Citadel model can
     * satisfy (they are all typed on {@code LivingEntityRenderState} so their {@code setupAnim} can read the
     * source entity off the state). Same shape as {@code DeepOneRenderer.DeepOneItemInHandLayer}: a plain
     * RenderLayer submitting the two {@code ItemStackRenderState}s the extract phase resolved. The pose maths is
     * the original's, unchanged — note it never used vanilla's (1, 2, -10)/16 hand offsets.
     */
    class ItemLayer extends RenderLayer<RenderState, LicowitchModel> {

        public ItemLayer() {
            super(LicowitchRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            submitArmWithItem(state, state.rightHandItemState, state.rightHandItemStack, HumanoidArm.RIGHT, poseStack, submitNodeCollector, lightCoords);
            submitArmWithItem(state, state.leftHandItemState, state.leftHandItemStack, HumanoidArm.LEFT, poseStack, submitNodeCollector, lightCoords);
        }

        private void submitArmWithItem(RenderState state, ItemStackRenderState item, ItemStack itemStack, HumanoidArm humanoidArm, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords) {
            if (item.isEmpty()) {
                return;
            }
            boolean crossedArms = state.crossedArms;
            boolean staff = itemStack.is(ACItemRegistry.SUGAR_STAFF.get());
            poseStack.pushPose();
            if (crossedArms) {
                this.getParentModel().translateToCrossedArms(humanoidArm, poseStack);
            } else {
                this.getParentModel().translateToHand(state, humanoidArm, poseStack);
            }
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            boolean flag = humanoidArm == HumanoidArm.LEFT;
            if (crossedArms) {
                poseStack.translate(0.0F, 0.125F, -0.125F);
            } else {
                poseStack.translate((float) (flag ? 1 : -1) * 0.0325F, 0.125F, -0.125F);
            }
            if (staff) {
                float forwardsBend = state.staffForwardsBend;
                if (crossedArms) {
                    poseStack.translate(0.0F, 0, 0.1F);
                    poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(5F));
                    poseStack.mulPose(Axis.XP.rotationDegrees(flag ? 20.0F : -20.0F));
                    poseStack.translate(0.0F, 0, -0.05F);
                } else {
                    poseStack.mulPose(Axis.XP.rotationDegrees(-2.5F));
                }
                poseStack.translate(0F, -0.25F * forwardsBend, 0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(forwardsBend * -90F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(10.0F));
            }
            // The original guarded this on getAnimation() == ANIMATION_EAT; the extracted intensity is 0 outside
            // that animation and a 0-degree rotation is the identity, so the guard is folded into the value.
            poseStack.mulPose(Axis.XP.rotationDegrees(state.eatAnimationIntensity * 30.0F));
            item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }
}
