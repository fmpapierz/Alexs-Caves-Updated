package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drops the underwater screen overlay while riding a submarine. NeoForge guards the single {@code submitWater} call
 * site in {@code submit} with {@code ClientHooks.renderWaterOverlay} ({@code RenderBlockScreenEffectEvent} with
 * {@code OverlayType.WATER}), so a HEAD-cancel on the callee is exactly equivalent — and unlike cancelling
 * {@code submit}, it leaves the fire overlay and the item-activation animation alone. The handler is static because
 * the target is. {@code minecraft.player} is the same object NeoForge passes as {@code event.getPlayer()}: the
 * patched {@code submit} binds {@code Player player = this.minecraft.player;}.
 */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {

    @Inject(method = "submitWater(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
            at = @At("HEAD"), cancellable = true)
    private static void alexscaves$suppressWaterOverlayInSubmarine(Minecraft minecraft, PoseStack poseStack,
                                                                   SubmitNodeCollector submitNodeCollector,
                                                                   CallbackInfo ci) {
        if (ACClientEventHooks.shouldCancelWaterScreenEffect(minecraft.player)) {
            ci.cancel();
        }
    }
}
