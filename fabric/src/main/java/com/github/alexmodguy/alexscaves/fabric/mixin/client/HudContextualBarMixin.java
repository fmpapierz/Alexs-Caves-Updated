package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACHudHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hides the contextual info bar while possessing a mob. NeoForge splits vanilla's call out into its own
 * {@code CONTEXTUAL_INFO_BAR} layer and AC cancels that layer; Fabric's {@code VanillaHudElements.INFO_BAR} is not
 * the counterpart — it wraps {@code ContextualBar.extractBackground}, not {@code extractRenderState} — so the call
 * itself has to be suppressed. It is the only {@code extractRenderState} invocation in
 * {@code Hud.extractHotbarAndDecorations}, so no ordinal is needed.
 *
 * <p>The BACKGROUND is suppressed too, and that was a port regression when it was not: 1.21.1 cancelled
 * {@code EXPERIENCE_BAR} outright, but 26.2 split it into the bar and a separate background frame. Hiding only the
 * bar left an empty XP frame floating on an otherwise-blank screen for the whole possession — reported in game as
 * "all gui disappears except the experience bar". NeoForge cancels both layers for the same reason.
 */
@Mixin(Hud.class)
public class HudContextualBarMixin {

    @WrapWithCondition(method = "extractHotbarAndDecorations(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private boolean alexscaves$suppressContextualInfoBar(ContextualBar bar, GuiGraphicsExtractor graphics,
                                                         DeltaTracker deltaTracker) {
        return !ACHudHandler.hideWhilePossessing();
    }

    @WrapWithCondition(method = "extractHotbarAndDecorations(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private boolean alexscaves$suppressContextualInfoBarBackground(ContextualBar bar, GuiGraphicsExtractor graphics,
                                                                   DeltaTracker deltaTracker) {
        return !ACHudHandler.hideWhilePossessing();
    }
}
