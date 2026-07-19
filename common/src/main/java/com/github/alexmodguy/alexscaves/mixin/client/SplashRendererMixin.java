package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACClientEventHandlers;
import com.github.alexmodguy.alexscaves.client.event.ACSplashOverride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AC-native replacement for Citadel's {@code EventRenderSplashText.Pre}. 26.2's {@code SplashRenderer} holds
 * a {@link Component} (colour lives in its {@link Style}) and emits through an ActiveTextCollector, so a
 * recolour is a Component swap rather than a colour-constant modification. 16776960 is the default colour
 * reported to the handler, preserved from the old event contract.
 *
 * <p>The swap is reverted at RETURN: {@code CHRISTMAS}/{@code NEW_YEAR}/{@code HALLOWEEN} are static
 * {@code SplashRenderer} singletons, so leaving the field overwritten would clobber a shared instance for
 * the rest of the session.
 */
@Mixin(SplashRenderer.class)
public class SplashRendererMixin {

    @Mutable
    @Shadow
    @Final
    private Component splash;

    @Unique
    private Component alexscaves$originalSplash;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void ac_splashTextPre(GuiGraphicsExtractor graphics, int screenWidth, Font font, float alpha,
                                  CallbackInfo ci) {
        ACSplashOverride override = ACClientEventHandlers.splashTextPre(this.splash.getString(), graphics,
                Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks(), 16776960);
        if (override != null) {
            this.alexscaves$originalSplash = this.splash;
            this.splash = Component.literal(override.text())
                    .setStyle(Style.EMPTY.withColor(override.color()));
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void ac_splashTextRestore(GuiGraphicsExtractor graphics, int screenWidth, Font font, float alpha,
                                      CallbackInfo ci) {
        if (this.alexscaves$originalSplash != null) {
            this.splash = this.alexscaves$originalSplash;
            this.alexscaves$originalSplash = null;
        }
    }
}
