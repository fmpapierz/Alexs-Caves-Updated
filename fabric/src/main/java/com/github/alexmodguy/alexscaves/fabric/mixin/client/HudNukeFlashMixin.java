package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACHudHandler;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Paints the nuke flash over the whole HUD. NeoForge posts {@code RenderGuiEvent.Post} at the end of
 * {@code GuiLayerManager.render()}, which its patched {@link Hud#extractRenderState} calls as the last statement
 * inside the {@code !(screen instanceof LevelLoadingScreen)} branch. TAIL rather than RETURN because vanilla's method
 * has two returns — the {@code LevelLoadingScreen} early-out and the final one — and only the final one corresponds.
 * Notably this is not gated on {@code isHidden}, so the flash still draws with the HUD toggled off, as on NeoForge.
 *
 * <p>No {@code HudElementRegistry} position reproduces this: {@code addLast} appends to the deferred-subtitles
 * stratum (after any open screen, and skipped entirely when the HUD is hidden), and attaching after
 * {@code PLAYER_LIST} inherits the {@code !isHidden} condition.
 */
@Mixin(Hud.class)
public class HudNukeFlashMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("TAIL"))
    private void alexscaves$nukeFlash(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        // AC's two fullscreen overlays, in 1.21.1's order: flash first, possession mask on top.
        ACHudHandler.drawNukeFlash(graphics, deltaTracker);
        ACHudHandler.drawWatcherPossession(graphics, deltaTracker);
    }
}
