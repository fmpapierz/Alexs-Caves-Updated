package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACFluidOverlays;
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
}
