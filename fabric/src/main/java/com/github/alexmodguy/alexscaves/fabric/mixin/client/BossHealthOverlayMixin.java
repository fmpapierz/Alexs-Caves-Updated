package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACHudHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/**
 * Draws AC's own boss bars on Fabric. NeoForge posts {@code CustomizeGuiOverlayEvent.BossEventProgress} per bar from
 * inside vanilla's loop, letting AC cancel the vanilla bar, draw its own, and bump the row advance; Fabric has no
 * such event and Mixin cannot cleanly reach a loop body, so the loop is reimplemented here.
 *
 * <p>The HEAD-cancel only takes over when an AC bar is actually on screen — otherwise vanilla runs untouched, which
 * keeps the blast radius (other mods mixing into this method) limited to AC boss fights.
 *
 * <p>The loop mirrors vanilla's layout with AC's bar substituted in. It deliberately does NOT reproduce NeoForge's
 * own double-advance (its patch adds {@code yOffset += 10 + 9;} on top of {@code yOffset += getIncrement();}, so a
 * vanilla bar advances 38px there rather than 19). That is a NeoForge bug, not AC's, and it is only reachable while
 * an AC boss and a vanilla boss are on screen together — matching it would mean writing a known-wrong constant here.
 */
@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private Map<UUID, LerpingBossEvent> events;

    @Shadow
    private void extractBar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event) {
        throw new AssertionError();
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"), cancellable = true)
    private void alexscaves$acBossBars(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.events.isEmpty()) {
            return;
        }
        boolean anyAcBar = false;
        for (UUID id : this.events.keySet()) {
            if (ACHudHandler.isAcBossBar(id)) {
                anyAcBar = true;
                break;
            }
        }
        if (!anyAcBar) {
            return;
        }
        ci.cancel();
        graphics.nextStratum();
        ProfilerFiller profiler = Profiler.get();
        profiler.push("bossHealth");
        int screenWidth = graphics.guiWidth();
        int yOffset = 12;

        for (LerpingBossEvent event : this.events.values()) {
            int xLeft = screenWidth / 2 - 91;
            int yo = yOffset;
            int increment = 10 + this.minecraft.font.lineHeight;
            if (ACHudHandler.isAcBossBar(event.getId())) {
                ACHudHandler.drawAcBossBar(graphics, xLeft, yo, event);
                increment += ACHudHandler.AC_BOSS_BAR_INCREMENT_DELTA;
            } else {
                this.extractBar(graphics, xLeft, yo, event);
                Component msg = event.getName();
                int width = this.minecraft.font.width(msg);
                int x = screenWidth / 2 - width / 2;
                int y = yo - 9;
                graphics.text(this.minecraft.font, msg, x, y, -1);
            }
            yOffset += increment;
            if (yOffset >= graphics.guiHeight() / 3) {
                break;
            }
        }

        profiler.pop();
    }
}
