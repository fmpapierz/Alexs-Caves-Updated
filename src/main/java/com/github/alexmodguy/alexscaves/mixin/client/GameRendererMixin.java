package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.entity.SubmarineRenderer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.ACPotionEffectLayer;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    // TODO(26.2-render): 'darkenWorldAmount' was removed in 26.2; closest equivalent is
    // 'bossOverlayWorldDarkening' (lerped via bossOverlayWorldDarkening(float)). The nuke-sky
    // darkening effect needs reworking against the new gameRenderState extraction pipeline.
    @Shadow
    private float bossOverlayWorldDarkening;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Shadow
    @Final
    private Camera mainCamera;

    @Inject(
            method = {"Lnet/minecraft/client/renderer/GameRenderer;tick()V"},
            remap = true,
            at = @At(value = "TAIL")
    )
    public void ac_tick(CallbackInfo ci) {
        if (((ClientProxy) AlexsCaves.PROXY).renderNukeSkyDarkFor > 0 && bossOverlayWorldDarkening < 1.0F) {
            bossOverlayWorldDarkening = Math.min(bossOverlayWorldDarkening + 0.3F, 1.0F);
        }
    }

    // render(DeltaTracker, Z)V still exists in 26.2.
    // TODO(26.2-render): the @At INVOKE target Lighting.setupFor3DItems()V was REMOVED in 26.2
    // (Lighting is now instance-based with setupFor(Lighting.Entry)). This injection point will
    // not resolve at mixin-apply time and needs a new anchor in the 26.2 render path.
    @Inject(
            method = {"Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"},
            remap = true,
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/Lighting;setupFor3DItems()V",
                    shift = At.Shift.AFTER
            )
    )
    public void ac_render(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        ((ClientProxy) AlexsCaves.PROXY).preScreenRender(partialTick);
    }


    // In 1.21, renderLevel signature changed: renderLevel(FJPoseStack)V -> renderLevel(DeltaTracker)V
    // Also renderItemInHand changed: renderItemInHand(PoseStack, Camera, F)V -> renderItemInHand(Camera, F, Matrix4f)V
    @Inject(
            method = {"Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"},
            remap = true,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;FLorg/joml/Matrix4fc;)V",
                    shift = At.Shift.BEFORE
            )
    )
    public void ac_renderLevel(DeltaTracker deltaTracker, CallbackInfo ci) {
        float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(true);
        Entity player = Minecraft.getInstance().getCameraEntity();
        if (player != null && player.isPassenger() && player.getVehicle() instanceof SubmarineEntity submarine && SubmarineRenderer.isFirstPersonFloodlightsMode(submarine)) {
            Vec3 offset = submarine.getPosition(partialTicks).subtract(player.getEyePosition(partialTicks));
            // Create our own PoseStack with camera rotation applied
            PoseStack poseStack = new PoseStack();
            // Apply camera rotation (conjugate to get the view matrix rotation)
            Quaternionf cameraRotation = mainCamera.rotation().conjugate(new Quaternionf());
            poseStack.mulPose(cameraRotation);
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            // TODO(26.2-render): RenderBuffers.bufferSource()/MultiBufferSource were removed in 26.2.
            // First-person submarine rendering must be re-routed through the new SubmitNodeCollector
            // submit pipeline. Compute-only translation preserved above; draw call stubbed.
            // SubmarineRenderer.renderSubFirstPerson(submarine, partialTicks, poseStack, <SubmitNodeCollector>);
            poseStack.popPose();
        }
    }

    @Inject(
            method = {"Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"},
            remap = true,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;FLorg/joml/Matrix4fc;)V",
                    shift = At.Shift.AFTER
            )
    )
    public void ac_renderLevelAfterHand(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (Minecraft.getInstance().getCameraEntity() instanceof LivingEntity living && living.hasEffect(ACEffectRegistry.BUBBLED) && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            // For first-person screen overlay effects, we don't apply camera rotation
            // The effect should stay fixed on screen regardless of where the player looks
            PoseStack poseStack = new PoseStack();
            ACPotionEffectLayer.renderBubbledFirstPerson(poseStack);
            // TODO(26.2-render): MultiBufferSource.BufferSource / renderBuffers().bufferSource() and
            // endBatch() were removed in 26.2. The bubbled first-person overlay must be re-routed
            // through the new SubmitNodeCollector submit pipeline and flushed by the engine.
        }
    }
}
