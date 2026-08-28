package com.github.alexmodguy.alexscaves.client.event;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.server.entity.item.NuclearBombEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.*;
import com.github.alexmodguy.alexscaves.server.entity.util.*;
import com.github.alexmodguy.alexscaves.server.item.*;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.citadel.client.tick.ClientTickRateTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Loader-agnostic bodies of the four Citadel-dispatched client handlers. NeoForge feeds these from its
 * {@code EVENT_BUS} translators in {@code ClientEvents}; Fabric feeds them from
 * {@code CitadelFabricClientEvents}.
 */
public final class ACClientEventHandlers {

    private ACClientEventHandlers() {
    }

    public static void setupEntityRotations(LivingEntity entity, EntityModel<?> model, PoseStack poseStack,
            float bodyYRot, float partialTicks) {
        if (entity instanceof MagneticEntityAccessor magnetic) {
            float width = entity.getBbWidth();
            float height = entity.getBbHeight();
            float progress = magnetic.getAttachmentProgress(partialTicks);
            float prevProg = 1F - progress;
            float bodyRot = 180.0F - bodyYRot;
            if (magnetic.getMagneticAttachmentFace().getAxis() != Direction.Axis.Y) {
                poseStack.mulPose(Axis.YN.rotationDegrees(bodyRot));
            }
            rotateForAngle(entity, poseStack, magnetic.getPrevMagneticAttachmentFace(), prevProg,
                    width, height);
            rotateForAngle(entity, poseStack, magnetic.getMagneticAttachmentFace(), progress,
                    width, height);
        }
    }

    /**
     * Turns a magnetically attached mob's head so the model looks along its attachment face, applied to the
     * already-extracted render state rather than to the live entity.
     *
     * <p>The 1.21.1 version flipped the entity's own {@code yHeadRot}/{@code yHeadRotO}/{@code xRot}/
     * {@code xRotO} before the render and put them back after it. That cannot work in 26.2, because
     * {@code Entity#setXRot} is no longer a plain assignment -- it is
     * {@code this.xRot = Math.clamp(xRot % 360.0F, -90.0F, 90.0F)} -- while {@code xRotO} is still a bare
     * public field. So {@code setXRot(180 - getXRot()); xRotO = 180 - xRotO} on a mob looking level stored
     * {@code xRot = 90} next to {@code xRotO = 180}, and {@code entity.getXRot(partialTicks)} swept the head
     * through those 90 degrees on every tick, over and over: the "head spazzing" this replaces.
     *
     * <p>{@code state.yRot} is {@code wrapDegrees(headRot - bodyRot)}, so negating it mirrors the head about
     * the body exactly as the old {@code yHeadRot' = 2 * yBodyRot - yHeadRot} did; {@code state.xRot} is the
     * head pitch in that same body-relative frame, so negating it mirrors the pitch. Nothing here can
     * accumulate or drift: extraction rewrites both fields from scratch every frame, so there is no saved
     * value to restore and no live rotation left mutated for the next frame to read.
     *
     * <p>Pitch does not mean the same thing for every entity here, though. A player steers through
     * {@code Entity#turn}, which {@code EntityMagnetismMixin} redirects into
     * {@link MagnetUtil#turnEntityOnMagnet}, and that stores the pitch around the attachment face's magnet
     * offset -- {@code -180} on a ceiling, {@code -90} on a wall. A mob never calls {@code turn}, so its pitch
     * stays in the ordinary {@code -90..90} range. Both branches below therefore take that offset back out for
     * players before doing anything else with the value.
     */
    public static void applyMagnetHeadRotation(LivingEntity entity, LivingEntityRenderState state) {
        Direction face = MagnetUtil.getEntityMagneticDirection(entity);
        if (face == Direction.UP) {
            if (entity instanceof Player) {
                // Undo the -180 ceiling magnet offset, so the mirror below works on the same plain pitch a mob
                // carries. Without it the mirror lands 180 degrees out and draws the player's head the right
                // way up on an upside-down body. 1.20.1 wrote the pair as a single "180 - pitch", which is
                // this branch for a player and 180 degrees out for a mob -- one formula could only ever suit
                // one of the two.
                state.xRot += 180.0F;
            }
            // setupEntityRotations already turns the whole model over for a ceiling attachment, so the head only
            // needs its pitch and yaw mirrored to stay consistent with that frame. Adding the old 180 on top of
            // the body flip cancelled it and left the head sitting right way up on an upside-down mob.
            state.yRot = -state.yRot;
            state.xRot = -state.xRot;
        } else if (face != Direction.DOWN && entity instanceof Player) {
            // Wall attachment: the same offset removal, for the -90 a wall magnet frame stores. Mobs have no
            // offset to remove and are left alone, exactly as in 1.21.1.
            state.xRot += 90.0F;
        }
    }

    /**
     * {@code leftHand} is Citadel's isLeftHand; AC poses both arms on every call and ignores it.
     * {@code alreadyHandled} is the incoming result of any earlier listener. Returns true if the hand pose
     * was handled by AC (or was already handled on the way in).
     */
    public static boolean posePlayerHand(HumanoidRenderState renderState, HumanoidModel<?> model, boolean leftHand,
            boolean alreadyHandled) {
        boolean handled = alreadyHandled;
        // 26.2: Citadel's EventPosePlayerHand no longer carries the entity (getEntityIn removed); recover it from
        // the render state via the ACRenderStateSource duck (LivingEntityRenderStateMixin + the extract mixin).
        LivingEntity player = ((com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource) renderState).ac_getSourceEntity();
        if (player == null) {
            return handled;
        }
        float f = Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
        float rightHandResistorShieldUseProgress = 0.0F;
        float leftHandResistorShieldUseProgress = 0.0F;
        float rightHandGalenaGauntletUseProgress = 0.0F;
        float leftHandGalenaGauntletUseProgress = 0.0F;
        float rightHandSpearUseProgress = 0.0F;
        float leftHandSpearUseProgress = 0.0F;
        float rightHandRaygunUseProgress = 0.0F;
        float leftHandRaygunUseProgress = 0.0F;
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof ResistorShieldItem) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                rightHandResistorShieldUseProgress = Math.max(rightHandResistorShieldUseProgress,
                        ResistorShieldItem.getLerpedUseTime(player.getItemInHand(InteractionHand.MAIN_HAND), f));
            } else {
                leftHandResistorShieldUseProgress = Math.max(leftHandResistorShieldUseProgress,
                        ResistorShieldItem.getLerpedUseTime(player.getItemInHand(InteractionHand.MAIN_HAND), f));
            }
        }
        if (player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof ResistorShieldItem) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                leftHandResistorShieldUseProgress = Math.max(leftHandResistorShieldUseProgress,
                        ResistorShieldItem.getLerpedUseTime(player.getItemInHand(InteractionHand.OFF_HAND), f));
            } else {
                rightHandResistorShieldUseProgress = Math.max(rightHandResistorShieldUseProgress,
                        ResistorShieldItem.getLerpedUseTime(player.getItemInHand(InteractionHand.OFF_HAND), f));
            }
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof GalenaGauntletItem) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                rightHandGalenaGauntletUseProgress = Math.max(rightHandGalenaGauntletUseProgress,
                        GalenaGauntletItem.getLerpedUseTime(player.getItemInHand(InteractionHand.MAIN_HAND), f));
            } else {
                leftHandGalenaGauntletUseProgress = Math.max(leftHandGalenaGauntletUseProgress,
                        GalenaGauntletItem.getLerpedUseTime(player.getItemInHand(InteractionHand.MAIN_HAND), f));
            }
        }
        if (player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof GalenaGauntletItem) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                leftHandGalenaGauntletUseProgress = Math.max(leftHandGalenaGauntletUseProgress,
                        GalenaGauntletItem.getLerpedUseTime(player.getItemInHand(InteractionHand.OFF_HAND), f));
            } else {
                rightHandGalenaGauntletUseProgress = Math.max(rightHandGalenaGauntletUseProgress,
                        GalenaGauntletItem.getLerpedUseTime(player.getItemInHand(InteractionHand.OFF_HAND), f));
            }
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof SpearItem && player.isUsingItem()
                && player.getUseItemRemainingTicks() > 0) {
            float f7 = (player.getItemInHand(InteractionHand.MAIN_HAND).getUseDuration(player)
                    - ((float) player.getUseItemRemainingTicks() - f + 1.0F))
                    / 10.0F;
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                rightHandSpearUseProgress = Math.max(rightHandSpearUseProgress, f7);
            } else {
                leftHandSpearUseProgress = Math.max(leftHandSpearUseProgress, f7);
            }
        }
        if (player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof SpearItem && player.isUsingItem()
                && player.getUseItemRemainingTicks() > 0) {
            float f7 = (player.getItemInHand(InteractionHand.OFF_HAND).getUseDuration(player)
                    - ((float) player.getUseItemRemainingTicks() - f + 1.0F))
                    / 10.0F;
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                leftHandSpearUseProgress = Math.max(leftHandSpearUseProgress, f7);
            } else {
                rightHandSpearUseProgress = Math.max(rightHandSpearUseProgress, f7);
            }
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof RaygunItem) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                rightHandRaygunUseProgress = Math.max(rightHandRaygunUseProgress,
                        RaygunItem.getLerpedUseTime(player.getItemInHand(InteractionHand.MAIN_HAND), f));
            } else {
                leftHandRaygunUseProgress = Math.max(leftHandRaygunUseProgress,
                        RaygunItem.getLerpedUseTime(player.getItemInHand(InteractionHand.MAIN_HAND), f));
            }
        }
        if (player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof RaygunItem) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                leftHandRaygunUseProgress = Math.max(leftHandRaygunUseProgress,
                        RaygunItem.getLerpedUseTime(player.getItemInHand(InteractionHand.OFF_HAND), f));
            } else {
                rightHandRaygunUseProgress = Math.max(rightHandRaygunUseProgress,
                        RaygunItem.getLerpedUseTime(player.getItemInHand(InteractionHand.OFF_HAND), f));
            }
        }
        if (player.isPassenger() && player.getVehicle() instanceof SubterranodonEntity subterranodon) {
            float flight = subterranodon.getFlyProgress(f) - subterranodon.getHoverProgress(f);
            if (flight > 0.0F) {
                model.leftArm.xRot = -(float) Math.toRadians(180F) * flight;
                model.leftArm.zRot = (float) Math.toRadians(-10F) * flight;
                model.rightArm.xRot = -(float) Math.toRadians(180F) * flight;
                model.rightArm.zRot = (float) Math.toRadians(10F) * flight;
            }
            handled = true;
        }
        if (leftHandResistorShieldUseProgress > 0.0F) {
            float useProgress = Math.min(10F, leftHandResistorShieldUseProgress) / 10F;
            float useProgressTurn = Math.min(useProgress * 4F, 1F);
            float useProgressUp = (float) Math.sin(useProgress * Math.PI);
            // 1.21.1 read HumanoidModel.crouching; 26.2 removed that field and HumanoidModel#setupAnim
            // now reads the same flag straight off the render state, so this is the direct equivalent
            // (and, unlike the live entity, it is the value the rest of this pose was built from).
            float armTilt = renderState.isCrouching ? 120F : 80F;
            model.leftArm.xRot = -(float) Math.toRadians(armTilt)
                    - (float) Math.toRadians(80F) * useProgressUp;
            model.leftArm.yRot = (float) Math.toRadians(20F) * useProgressTurn;
            handled = true;
        }
        if (rightHandResistorShieldUseProgress > 0.0F) {
            float useProgress = Math.min(10F, rightHandResistorShieldUseProgress) / 10F;
            float useProgressTurn = Math.min(useProgress * 4F, 1F);
            float useProgressUp = (float) Math.sin(useProgress * Math.PI);
            // See the left-arm branch: HumanoidRenderState.isCrouching replaces HumanoidModel.crouching.
            float armTilt = renderState.isCrouching ? 120F : 80F;
            model.rightArm.xRot = -(float) Math.toRadians(armTilt)
                    - (float) Math.toRadians(80F) * useProgressUp;
            model.rightArm.yRot = -(float) Math.toRadians(20F) * useProgressTurn;
            handled = true;
        }
        if (leftHandGalenaGauntletUseProgress > 0.0F) {
            float useProgress = Math.min(5F, leftHandGalenaGauntletUseProgress) / 5F;
            model.leftArm.xRot = (model.head.xRot - (float) Math.toRadians(80F)) * useProgress;
            model.leftArm.yRot = model.head.yRot * useProgress;
            handled = true;
        }
        if (rightHandGalenaGauntletUseProgress > 0.0F) {
            float useProgress = Math.min(5F, rightHandGalenaGauntletUseProgress) / 5F;
            model.rightArm.xRot = (model.head.xRot - (float) Math.toRadians(80F)) * useProgress;
            model.rightArm.yRot = model.head.yRot * useProgress;
            handled = true;
        }
        if (leftHandSpearUseProgress > 0.0F) {
            float useProgress = Math.min(1F, leftHandSpearUseProgress);
            float useProgressMiddle = (float) Math.sin(useProgress * Math.PI);
            model.leftArm.xRot = useProgress * ((float) Math.toRadians(-180F) + model.head.xRot);
            model.leftArm.yRot = useProgressMiddle
                    * ((float) Math.toRadians(-25F) - model.head.yRot);
            model.leftArm.zRot = useProgress * (float) Math.toRadians(50F) - (float) Math.toRadians(25F);
            handled = true;
        }
        if (rightHandSpearUseProgress > 0.0F) {
            float useProgress = Math.min(1F, rightHandSpearUseProgress);
            float useProgressMiddle = (float) Math.sin(useProgress * Math.PI);
            model.rightArm.xRot = useProgress * ((float) Math.toRadians(-180F) + model.head.xRot);
            model.rightArm.yRot = useProgressMiddle
                    * ((float) Math.toRadians(25F) - model.head.yRot);
            model.rightArm.zRot = useProgress * -(float) Math.toRadians(50F) + (float) Math.toRadians(25F);
            handled = true;
        }
        if (player.getVehicle() instanceof NuclearBombEntity) {
            float ageInTicks = player.tickCount + f;
            model.rightArm.xRot = (float) Math.toRadians(-170F);
            model.rightArm.yRot = (float) Math.toRadians(100F)
                    + (float) Math.cos(ageInTicks * 0.35F) * (float) Math.toRadians(20F);
            model.rightArm.zRot = (float) Math.sin(ageInTicks * 0.35F) * (float) Math.toRadians(50F)
                    - (float) Math.toRadians(70F);
            model.leftArm.yRot = (float) Math.toRadians(30F);
            handled = true;
        }
        if (leftHandRaygunUseProgress > 0.0F) {
            float useProgress = Math.min(5F, leftHandRaygunUseProgress) / 5F;
            model.leftArm.xRot = (model.head.xRot - (float) Math.toRadians(80F)) * useProgress;
            model.leftArm.yRot = model.head.yRot * useProgress;
            model.leftArm.zRot = 0;
            handled = true;
        }
        if (rightHandRaygunUseProgress > 0.0F) {
            float useProgress = Math.min(5F, rightHandRaygunUseProgress) / 5F;
            model.rightArm.xRot = (model.head.xRot - (float) Math.toRadians(80F)) * useProgress;
            model.rightArm.yRot = model.head.yRot * useProgress;
            model.rightArm.zRot = 0;
            handled = true;
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof ShotGumItem
                && ShotGumItem.shouldBeHeldUpright(player.getItemInHand(InteractionHand.MAIN_HAND))) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                model.rightArm.xRot = (model.head.xRot - (float) Math.toRadians(70F));
                model.rightArm.yRot = model.head.yRot;
                model.rightArm.zRot = 0;
                model.leftArm.xRot = model.head.xRot - (float) Math.toRadians(70F);
                model.leftArm.yRot = model.head.yRot + (float) Math.toRadians(40F);
                model.leftArm.zRot = (float) Math.toRadians(20F);
            } else {
                model.leftArm.xRot = (model.head.xRot - (float) Math.toRadians(70F));
                model.leftArm.yRot = model.head.yRot;
                model.leftArm.zRot = 0;
                model.rightArm.xRot = model.head.xRot - (float) Math.toRadians(70F);
                model.rightArm.yRot = model.head.yRot + (float) Math.toRadians(-40F);
                model.rightArm.zRot = (float) Math.toRadians(-20F);
            }
            handled = true;
        }
        if (player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof ShotGumItem
                && ShotGumItem.shouldBeHeldUpright(player.getItemInHand(InteractionHand.OFF_HAND))) {
            if (player.getMainArm() == HumanoidArm.RIGHT) {
                model.leftArm.xRot = (model.head.xRot - (float) Math.toRadians(70F));
                model.leftArm.yRot = model.head.yRot;
                model.leftArm.zRot = 0;
                model.rightArm.xRot = model.head.xRot - (float) Math.toRadians(70F);
                model.rightArm.yRot = model.head.yRot + (float) Math.toRadians(-40F);
                model.rightArm.zRot = (float) Math.toRadians(-20F);

            } else {
                model.rightArm.xRot = (model.head.xRot - (float) Math.toRadians(70F));
                model.rightArm.yRot = model.head.yRot;
                model.rightArm.zRot = 0;
                model.leftArm.xRot = model.head.xRot - (float) Math.toRadians(70F);
                model.leftArm.yRot = model.head.yRot + (float) Math.toRadians(40F);
                model.leftArm.zRot = (float) Math.toRadians(20F);
            }
            handled = true;
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof CandyCaneHookItem
                && CandyCaneHookItem.isActive(player.getItemInHand(InteractionHand.MAIN_HAND))
                && player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof CandyCaneHookItem
                && CandyCaneHookItem.isActive(player.getItemInHand(InteractionHand.OFF_HAND))
                && player.getVehicle() instanceof GumWormSegmentEntity) {
            float rightWiggle = -Math.min(player.xxa, 0F)
                    * (float) Math.sin(player.tickCount + AlexsCaves.PROXY.getPartialTicks()) * 25;
            float leftWiggle = Math.max(player.xxa, 0F)
                    * (float) Math.sin(player.tickCount + AlexsCaves.PROXY.getPartialTicks()) * 25;
            model.rightArm.xRot = (float) Math.toRadians(-100F + rightWiggle);
            model.leftArm.xRot = (float) Math.toRadians(-100F + leftWiggle);
            model.rightArm.yRot = (float) Math.toRadians(20F);
            model.leftArm.yRot = (float) Math.toRadians(-20F);
            model.rightLeg.xRot = (float) Math.toRadians(-20F);
            model.leftLeg.xRot = (float) Math.toRadians(20F);
            handled = true;
        }
        if (!handled && player.hasEffect(ACEffectRegistry.SUGAR_RUSH)
                && !AlexsCaves.PROXY.isFirstPersonPlayer(player)) {
            float speedModifier = 0.35F;
            if (AlexsCaves.COMMON_CONFIG.sugarRushSlowsTime.get()
                    && AlexsCaves.PROXY.isTickRateModificationActive(Minecraft.getInstance().level)) {
                float tickRate = ClientTickRateTracker.getForClient(Minecraft.getInstance()).getClientTickRate()
                        / 50.0F;
                speedModifier *= tickRate;
            }
            float deltaSpeed = 1.0F;
            float partialTicks = AlexsCaves.PROXY.getPartialTicks();
            float walkPos = player.walkAnimation.position(partialTicks);
            float walkSpeed = player.walkAnimation.speed(partialTicks);
            float headXRot = player.getViewXRot(partialTicks);
            float headYRot = Mth.lerp(partialTicks, player.yHeadRotO, player.yHeadRot)
                    - Mth.lerp(partialTicks, player.yBodyRotO, player.yBodyRot);
            model.rightArm.xRot = Mth.cos(walkPos * speedModifier + (float) Math.PI * 0.5F) * 2.0F
                    * walkSpeed * 0.5F / deltaSpeed;
            model.leftArm.xRot = Mth.cos(walkPos * speedModifier) * 2.0F * walkSpeed * 0.5F / deltaSpeed;
            model.rightArm.zRot = (Mth.sin(walkPos * -speedModifier + (float) Math.PI * 0.5F) + 2.5F) * 1.5F
                    * walkSpeed * 0.5F / deltaSpeed;
            model.leftArm.zRot = (Mth.sin(walkPos * -speedModifier) - 2.5F) * 1.5F * walkSpeed * 0.5F
                    / deltaSpeed;
            model.head.xRot = headXRot * ((float) Math.PI / 180F)
                    + Mth.cos(walkPos * speedModifier + (float) Math.PI) * 1.0F * walkSpeed * 0.5F / deltaSpeed;
            model.head.yRot = headYRot * ((float) Math.PI / 180F)
                    + Mth.sin(walkPos * speedModifier + (float) Math.PI) * 1.0F * walkSpeed * 0.5F / deltaSpeed;
            model.leftLeg.xRot = Mth.cos(walkPos * speedModifier + (float) Math.PI) * 4.0F * walkSpeed * 0.5F
                    / deltaSpeed;
            model.rightLeg.xRot = Mth.cos(walkPos * speedModifier) * 4.0F * walkSpeed * 0.5F / deltaSpeed;
            handled = true;
        }
        return handled;
    }

    /**
     * Returns null when AC has no splash text of its own to show.
     */
    public static ACSplashOverride splashTextPre(String splash, GuiGraphicsExtractor guiGraphics, float partialTicks,
            int color) {
        if (ClientProxy.hasACSplashText) {
            return new ACSplashOverride("30k downloads max", 0X00B6D5);
        }
        return null;
    }

    /**
     * Returns the outline colour to use; {@code color} returned unchanged means AC does not override it.
     */
    public static int getEntityOutlineColor(Entity entityIn, int color) {
        // Runs from EntityRendererExtractMixin for every entity every frame, including contexts with no local
        // player (entity previews, the panorama menu), so the player must be null-checked here.
        Player localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null && localPlayer.getUseItem().is(ACItemRegistry.TOTEM_OF_POSSESSION.get())) {
            ItemStack stack = localPlayer.getUseItem();
            UUID boundUUID = TotemOfPossessionItem.getBoundEntityUUID(stack);
            if (boundUUID != null && boundUUID.equals(entityIn.getUUID())) {
                color = 0xFF0000;
            }
        }
        if (entityIn instanceof ItemEntity item) {
            if (item.getItem().is(ACItemRegistry.TECTONIC_SHARD.get())) {
                color = 0XFFDB00;
            }
            if (item.getItem().is(ACItemRegistry.SWEET_TOOTH.get())) {
                color = 0XFF8ACD;
            }
        }
        return color;
    }

    private static void rotateForAngle(LivingEntity entity, PoseStack matrixStackIn, Direction rotate, float f,
            float width, float height) {
        boolean down = entity.zza < 0.0F;
        switch (rotate) {
            case DOWN:
                break;
            case UP:
                matrixStackIn.translate(0.0D, height * f, 0.0D);
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(-180.0F * f));
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(-180.0F * f));
                break;
            case NORTH:
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(90.0F * f));
                matrixStackIn.translate(0.0D, -0.25f * f, 0.0D);
                if (down) {
                    matrixStackIn.mulPose(Axis.YP.rotationDegrees(180.0F * f));
                }
                break;
            case SOUTH:
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(180 * f));
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(90.0F * f));
                matrixStackIn.translate(0.0D, -0.25f * f, 0.0D);
                if (down) {
                    matrixStackIn.mulPose(Axis.YP.rotationDegrees(180.0F * f));
                }
                break;
            case WEST:
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(90 * f));
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(90.0F * f));
                matrixStackIn.translate(0.0D, -0.25f * f, 0.0D);
                if (down) {
                    matrixStackIn.mulPose(Axis.YP.rotationDegrees(180.0F * f));
                }
                break;
            case EAST:
                matrixStackIn.mulPose(Axis.YP.rotationDegrees(-90 * f));
                matrixStackIn.mulPose(Axis.XP.rotationDegrees(90.0F * f));
                matrixStackIn.translate(0.0D, -0.25f * f, 0.0D);
                if (down) {
                    matrixStackIn.mulPose(Axis.YP.rotationDegrees(180.0F * f));
                }
                break;
        }
    }
}
