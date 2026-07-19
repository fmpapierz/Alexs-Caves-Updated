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
 * <p>The background is deliberately left alone: NeoForge does not cancel {@code CONTEXTUAL_INFO_BAR_BACKGROUND}.
 */
@Mixin(Hud.class)
public class HudContextualBarMixin {

    @WrapWithCondition(method = "extractHotbarAndDecorations(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private boolean alexscaves$suppressContextualInfoBar(ContextualBar bar, GuiGraphicsExtractor graphics,
                                                         DeltaTracker deltaTracker) {
        return !ACHudHandler.hideWhilePossessing();
    }
}
