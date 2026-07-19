package com.github.alexmodguy.alexscaves.fabric.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.event.ACHudHandler;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/**
 * Fabric HUD wiring. NeoForge drives {@link ACHudHandler} from {@code RenderGuiLayerEvent.Pre/Post}; here the Post
 * draws become {@code HudElement}s attached after their vanilla element, and the Pre cancels become
 * {@code replaceElement} wrappers. The element ids are not name-for-name equivalents across loaders:
 * NeoForge's {@code PLAYER_HEALTH} is {@code HEALTH_BAR} and its {@code SELECTED_ITEM_NAME} is
 * {@code HELD_ITEM_TOOLTIP}. The nuke flash and the contextual info bar have no {@code HudElementRegistry}
 * position matching NeoForge's and are handled by client mixins instead.
 */
public final class ACFabricHud {

    private static final Identifier MOUNT_METERS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "mount_meters");
    private static final Identifier IRRADIATED_HEARTS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "irradiated_hearts");

    private ACFabricHud() {
    }

    public static void register() {
        // The dino-meter and darkness-armor blocks share a local hudY within one draw, so they stay one element.
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, MOUNT_METERS,
                (guiGraphics, deltaTracker) -> ACHudHandler.drawMountAndArmorMeters(guiGraphics));
        HudElementRegistry.attachElementAfter(VanillaHudElements.HEALTH_BAR, IRRADIATED_HEARTS,
                (guiGraphics, deltaTracker) -> ACHudHandler.drawIrradiatedHearts(guiGraphics));

        // replaceElement's function is re-applied every frame by RootLayer.extractRenderState, and the returned
        // element evaluates its condition at draw time — the equivalent of NeoForge's per-frame setCanceled(true).
        // replaceElement composes rather than overwrites, so this must run exactly once.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (guiGraphics, deltaTracker) -> {
            if (ACHudHandler.hideWhilePossessing()) {
                return;
            }
            vanilla.extractRenderState(guiGraphics, deltaTracker);
        });
        HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP,
                vanilla -> (guiGraphics, deltaTracker) -> {
                    if (ACHudHandler.hideWhilePossessing()) {
                        return;
                    }
                    vanilla.extractRenderState(guiGraphics, deltaTracker);
                });
        HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL,
                vanilla -> (guiGraphics, deltaTracker) -> {
                    if (ACHudHandler.hideExperienceLevel()) {
                        return;
                    }
                    vanilla.extractRenderState(guiGraphics, deltaTracker);
                });
    }
}
