package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACFluidOverlays;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.ACPotionEffectLayer;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the acid / purple soda screen tint while submerged, the way vanilla draws its underwater overlay.
 *
 * <p>This is loader-agnostic on purpose. NeoForge's own fluid-overlay hook is dead in 26.2 — nothing calls
 * {@code IClientFluidTypeExtensions.renderOverlay}, and its {@code ScreenEffectRenderer.submitFluid} is only ever
 * reached from vanilla's own {@code submitWater} — so both loaders need the same injection.
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererFluidOverlayMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private static void buildQuad(VertexConsumer builder, Matrix4f pose, float x0, float y0, float x1, float y1,
                                  float z, float u0, float v0, float u1, float v1, int color) {
        throw new AssertionError();
    }

    // Anchored on the isOnFire() call, which is invoked exactly once here on both loaders: it lands just after
    // vanilla's water overlay and inherits the enclosing first-person / not-sleeping / not-spectator guards.
    @Inject(
            method = "submit(ZZFLnet/minecraft/client/renderer/SubmitNodeCollector;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
    private void ac_submitFluidOverlay(boolean isFirstPerson, boolean isSleeping, float partialTicks,
                                       SubmitNodeCollector submitNodeCollector, boolean hideGui, CallbackInfo ci) {
        LocalPlayer player = this.minecraft.player;
        Identifier texture = ACFluidOverlays.getOverlayTexture(player);
        if (texture == null) {
            return;
        }
        // Mirrors vanilla's own submitWater draw. The pose is a fresh identity stack, as it is at this point in
        // submit(): nothing there transforms it, the overlay draws are all submitted against the identity pose.
        PoseStack poseStack = new PoseStack();
        BlockPos eyePos = BlockPos.containing(player.getEyePosition());
        float brightness = Lightmap.getBrightness(player.level().dimensionType(),
                player.level().getMaxLocalRawBrightness(eyePos));
        int color = ARGB.colorFromFloat(0.1F, brightness, brightness, brightness);
        float u0 = -player.getYRot() / 64.0F;
        float v0 = player.getXRot() / 64.0F;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.blockScreenEffect(texture),
                (pose, builder) -> buildQuad(builder, pose.pose(), -1.0F, -1.0F, 1.0F, 1.0F, -0.5F,
                        u0 + 4.0F, v0 + 4.0F, u0, v0, color));
    }

    /**
     * The bubbled effect's first-person overlay: the bubble skin, then the inside-of-a-bubble sheen over it.
     *
     * <p>Pre-26.2 this was drawn from {@code GameRenderer.renderLevel} with the immediate-mode shader API
     * ({@code RenderSystem.setShader}, {@code BufferUploader.drawWithShader}), all of which 26.2 removed — and
     * that mixin is parked, so the hook was dead twice over. {@code ScreenEffectRenderer} is where 26.2 draws
     * first-person overlays (water, fire, powder snow), so the effect belongs here beside AC's acid and soda
     * tints, and inherits the same first-person / not-sleeping / not-spectator guards.</p>
     */
    @Inject(
            method = "submit(ZZFLnet/minecraft/client/renderer/SubmitNodeCollector;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
    private void ac_submitBubbledOverlay(boolean isFirstPerson, boolean isSleeping, float partialTicks,
                                         SubmitNodeCollector submitNodeCollector, boolean hideGui, CallbackInfo ci) {
        LocalPlayer player = this.minecraft.player;
        if (player == null || !player.hasEffect(ACEffectRegistry.BUBBLED)) {
            return;
        }
        PoseStack poseStack = new PoseStack();
        BlockPos eyePos = BlockPos.containing(player.getEyePosition());
        float brightness = Lightmap.getBrightness(player.level().dimensionType(),
                player.level().getMaxLocalRawBrightness(eyePos));
        // The bubble skin: fixed UVs spanning -0.5..1.5, fully opaque, exactly the original's quad.
        int outerColor = ARGB.colorFromFloat(1.0F, brightness, brightness, brightness);
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.blockScreenEffect(ACPotionEffectLayer.TEXTURE_BUBBLE_OVERLAY),
                (pose, builder) -> buildQuad(builder, pose.pose(), -1.0F, -1.0F, 1.0F, 1.0F, -0.5F,
                        1.5F, 1.5F, -0.5F, -0.5F, outerColor));
        // The sheen inside it, which drifts with where you look, at the original's 0.3 alpha.
        int innerColor = ARGB.colorFromFloat(0.3F, brightness, brightness, brightness);
        float u0 = -player.getYRot() / 64.0F;
        float v0 = player.getXRot() / 64.0F;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.blockScreenEffect(ACPotionEffectLayer.INSIDE_BUBBLE_TEXTURE),
                (pose, builder) -> buildQuad(builder, pose.pose(), -1.0F, -1.0F, 1.0F, 1.0F, -0.5F,
                        u0 + 4.0F, v0 + 4.0F, u0, v0, innerColor));
    }
}
