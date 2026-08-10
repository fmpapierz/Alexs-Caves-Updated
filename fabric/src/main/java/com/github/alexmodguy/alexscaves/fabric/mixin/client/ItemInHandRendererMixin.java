package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHooks;
import com.github.alexmodguy.alexscaves.client.render.misc.CaveMapRenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the first-person hand while possessing a mob. NeoForge wraps the two {@code submitArmWithItem} call sites in
 * {@code submitHandsWithItems} with {@code RenderHandEvent}; AC's condition is hand-independent, so cancelling the
 * callee at HEAD covers exactly those two sites and nothing else. Cancelling {@code submitHandsWithItems} instead
 * would additionally skip the xBob/yBob pose transforms that NeoForge still applies.
 */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {

    @Inject(method = "submitArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at = @At("HEAD"), cancellable = true)
    private void alexscaves$suppressHandWhilePossessing(AbstractClientPlayer player, float frameInterp, float xRot,
                                                        InteractionHand hand, float attackValue, ItemStack stack,
                                                        float inverseArmHeight, PoseStack poseStack,
                                                        SubmitNodeCollector submitNodeCollector, int lightCoords,
                                                        CallbackInfo ci) {
        if (ACClientEventHooks.shouldCancelHandRender()) {
            ci.cancel();
            return;
        }
        // A finished cave map is held up in front of the player like a vanilla filled map, one- or two-handed. The
        // choice needs the display context, which a minecraft:special model renderer never sees, so it is driven from
        // here instead - the counterpart of NeoForge's RenderHandEvent handler in ClientEvents.
        if (!player.isScoping() && CaveMapRenderHelper.shouldRenderAsCaveMap(stack)) {
            CaveMapRenderHelper.renderFirstPersonCaveMap(poseStack, submitNodeCollector, lightCoords, hand, stack,
                    frameInterp, inverseArmHeight, attackValue);
            ci.cancel();
        }
    }
}
