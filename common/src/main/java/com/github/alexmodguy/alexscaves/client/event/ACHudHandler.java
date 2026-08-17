package com.github.alexmodguy.alexscaves.client.event;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.server.entity.living.AtlatitanEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.CandicornEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.SubterranodonEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorsaurusEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.entity.util.RidingMeterMount;
import com.github.alexmodguy.alexscaves.server.item.DarknessArmorItem;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.UUID;

/**
 * Loader-agnostic HUD draws and suppression predicates. Both loaders hand a {@link GuiGraphicsExtractor}
 * at the same extract phase, so every draw below is shared verbatim: NeoForge feeds these from
 * RenderGuiLayerEvent / RenderGuiEvent / CustomizeGuiOverlayEvent translators, Fabric from
 * HudElements and mixins.
 */
public final class ACHudHandler {

    public static final Identifier POTION_EFFECT_HUD_OVERLAYS = Identifier
            .fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/potion_effect_hud_overlays.png");
    public static final Identifier BOSS_BAR_HUD_OVERLAYS = Identifier
            .fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/boss_bar_hud_overlays.png");
    public static final Identifier DINOSAUR_HUD_OVERLAYS = Identifier
            .fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/dinosaur_hud_overlays.png");
    public static final Identifier ARMOR_HUD_OVERLAYS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/misc/armor_hud_overlays.png");

    /** Extra vertical advance an AC boss bar adds on top of the caller's own increment. */
    public static final int AC_BOSS_BAR_INCREMENT_DELTA = 7;

    private ACHudHandler() {
    }

    public static boolean hideWhilePossessing() {
        Entity player = Minecraft.getInstance().getCameraEntity();
        return player instanceof PossessesCamera;
    }

    public static boolean hideExperienceLevel() {
        Entity player = Minecraft.getInstance().getCameraEntity();
        if (player instanceof PossessesCamera) {
            return true;
        }
        return player != null && player.getVehicle() instanceof RidingMeterMount dinosaur && dinosaur.hasRidingMeter();
    }

    // 26.2 re-port of the nuclear-blast white-out. The intensity ramp/fade (ClientProxy.nukeFlashAmount) was
    // preserved but its immediate-mode draw was stubbed; draw it here through the GUI pipeline as a full-screen
    // white fill so the world flashes blindingly bright at detonation, then fades to reveal the mushroom cloud.
    public static void drawNukeFlash(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
        if (!AlexsCaves.CLIENT_CONFIG.nuclearBombFlash.get()) {
            return;
        }
        float partial = deltaTracker.getGameTimeDeltaPartialTick(false);
        float flash = ((ClientProxy) AlexsCaves.PROXY).getNukeFlashAmount(partial);
        if (flash <= 0.001F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float intensity = mc.options.screenEffectScale().get().floatValue();
        float alpha = Math.min(1.0F, flash * intensity);
        if (alpha <= 0.001F) {
            return;
        }
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int color = (Math.round(alpha * 255.0F) << 24) | 0x00FFFFFF;
        guiGraphics.fill(0, 0, screenWidth, screenHeight, color);
    }

    /**
     * The Watcher possession mask — the other half of the 1.21.1 {@code ClientProxy#preScreenRender} pair, rehomed
     * exactly as the nuke flash above was.
     *
     * <p><b>This is what made possession look broken without it.</b> Reported in game as "a third-person view that
     * moves around wildly while my body stays still" — but the camera is faithful to 1.21.1 and the frozen body is
     * deliberate. What was missing is the mask: possession strength snaps to 1.0F the instant a Watcher takes the
     * camera and is driven back to 1.0F as the player mashes to escape, so this overlay is fully opaque at both
     * ends and the camera swoop was never meant to be seen raw.</p>
     */
    public static void drawWatcherPossession(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
        float partial = deltaTracker.getGameTimeDeltaPartialTick(false);
        float strength = AlexsCaves.PROXY.getPossessionStrengthAmount(partial);
        if (strength <= 0.001F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float intensity = mc.options.screenEffectScale().get().floatValue();
        // The clamp is load-bearing, not cosmetic: ARGB.white is floor(alpha * 255) << 24 with no clamping of its
        // own, so anything above 1.0F overflows the alpha byte into the RGB bits and the mask vanishes entirely.
        float alpha = Math.min(1.0F, strength * intensity);
        if (alpha <= 0.001F) {
            return;
        }
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        // 13-arg blit: width/height are the DESTINATION rect (the whole screen) while srcWidth/srcHeight and
        // textureWidth/textureHeight are both the texture's real 32x32, which makes the uv pair span exactly 0..1 —
        // the same hardcoded UVs the 1.21.1 POSITION_TEX quad used — so the texture stretches instead of tiling.
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ClientProxy.WATCHER_EFFECT, 0, 0, 0.0F, 0.0F,
                screenWidth, screenHeight, 32, 32, 32, 32, ARGB.white(alpha));
    }

    /**
     * The riding meter and the darkness-armor charge meter. These MUST stay in one call: the local
     * {@code hudY} is written by the riding-meter block and read by the darkness-armor block.
     */
    public static void drawMountAndArmorMeters(GuiGraphicsExtractor guiGraphics) {
        Player player = AlexsCaves.PROXY.getClientSidePlayer();
        int hudY = 0;
        if (player.getVehicle() instanceof RidingMeterMount mount && mount.hasRidingMeter()) {
            int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
            int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            // 1.21.1 read Math.max(gui.leftHeight, gui.rightHeight) here. Those are NeoForge-added
            // fields with no vanilla counterpart, so :common cannot touch them — but their value at
            // this point is a constant: NeoForge resets both to 39 at the top of Hud#extractRenderState
            // and only the health/armour/food/air layers bump them, every one of which runs after the
            // hotbar layer this draw is attached to (NeoForge RenderGuiLayerEvent.Post(HOTBAR), Fabric
            // attachElementAfter(HOTBAR)). 39 is therefore the exact 1.21.1 value on both loaders.
            int forgeGuiY = 39;
            if (player.getArmorValue() > 0 && mount instanceof SubterranodonEntity) {
                forgeGuiY += 25;
            }
            if (forgeGuiY < 53) {
                forgeGuiY = 53;
            }
            int j = screenWidth / 2 - AlexsCaves.CLIENT_CONFIG.subterranodonIndicatorX.get();
            int k = screenHeight - forgeGuiY - AlexsCaves.CLIENT_CONFIG.subterranodonIndicatorY.get();
            float f = mount.getMeterAmount();
            float invProgress = 1 - f;
            int uOffset = 0;
            int vOffset = 0;
            int dinoHeight = 31;
            if (mount instanceof TremorsaurusEntity) {
                vOffset = 63;
                k += 5;
                hudY = 20;
            } else if (mount instanceof AtlatitanEntity) {
                vOffset = 126;
                dinoHeight = 32;
                k += 3;
                hudY = 40;
            } else if (mount instanceof TremorzillaEntity tremorzilla) {
                vOffset = 193;
                if (tremorzilla.isPowered() && !tremorzilla.isFiring() && tremorzilla.getSpikesDownAmount() > 0) {
                    if (tremorzilla.tickCount / 2 % 2 == 1) {
                        vOffset = 251;
                    }
                    invProgress = 1F;
                }
                dinoHeight = 29;
                k += 5;
                hudY = 20;
            } else if (mount instanceof CandicornEntity) {
                vOffset = 280;
                dinoHeight = 25;
                hudY = 40;
                k += 4;
            } else {
                hudY = 40;
            }
            guiGraphics.pose().pushMatrix();
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED,
                    DINOSAUR_HUD_OVERLAYS, j, k, (float) uOffset, (float) (vOffset + dinoHeight), 43, dinoHeight,
                    128, 512);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED,
                    DINOSAUR_HUD_OVERLAYS, j, k, (float) uOffset, (float) vOffset, 43,
                    (int) Math.floor(dinoHeight * invProgress), 128, 512);
            guiGraphics.pose().popMatrix();
        }
        if (DarknessArmorItem.hasMeter(player)) {
            ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
            int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
            int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            // Same Math.max(leftHeight, rightHeight) == 39 as above, and this block has no armour
            // bump before the clamp, so the 1.21.1 result here is always the 53 floor.
            int forgeGuiY = 53;
            int j = screenWidth / 2 - AlexsCaves.CLIENT_CONFIG.subterranodonIndicatorX.get() + 13;
            int k = screenHeight - forgeGuiY - AlexsCaves.CLIENT_CONFIG.subterranodonIndicatorY.get() + 9 - hudY;
            float f = DarknessArmorItem.getMeterProgress(stack);
            float invProgress = 1 - f;
            int uvOffset = DarknessArmorItem.canChargeUp(stack) && f >= 1.0F ? 0 : 18;
            guiGraphics.pose().pushMatrix();
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARMOR_HUD_OVERLAYS, j, k, (float) uvOffset, 19F, 18, 19, 128, 128);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ARMOR_HUD_OVERLAYS, j, k, 0F, 0F, 18, (int) Math.floor(19 * invProgress), 128,
                    128);
            guiGraphics.pose().popMatrix();
        }
    }

    public static void drawIrradiatedHearts(GuiGraphicsExtractor guiGraphics) {
        Player player = AlexsCaves.PROXY.getClientSidePlayer();
        if (Minecraft.getInstance().gameMode.canHurtPlayer()
                && Minecraft.getInstance().getCameraEntity() instanceof Player
                && player.hasEffect(ACEffectRegistry.IRRADIATED)) {
            int leftHeight = 39;
            int width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
            int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            int health = Mth.ceil(player.getHealth());
            int forgeGuiTick = Minecraft.getInstance().gui.hud.getGuiTicks();
            AttributeInstance attrMaxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            float healthMax = (float) attrMaxHealth.getValue();
            float absorb = Mth.ceil(player.getAbsorptionAmount());

            int healthRows = Mth.ceil((healthMax + absorb) / 2.0F / 10.0F);
            int rowHeight = Math.max(10 - (healthRows - 2), 3);

            ClientProxy.random.setSeed(forgeGuiTick * 312871L);
            int left = width / 2 - 91;
            int top = height - leftHeight;
            int regen = -1;
            if (player.hasEffect(MobEffects.REGENERATION)) {
                regen = forgeGuiTick % Mth.ceil(healthMax + 5.0F);
            }
            final int heartV = player.level().getLevelData().isHardcore() ? 9 : 0;
            int heartU = 0;
            float absorbRemaining = absorb;
            guiGraphics.pose().pushMatrix();
            for (int i = Mth.ceil((healthMax + absorb) / 2.0F) - 1; i >= 0; --i) {
                int row = Mth.ceil((float) (i + 1) / 10.0F) - 1;
                int x = left + i % 10 * 8;
                int y = top - row * rowHeight;
                if (health <= 4) {
                    y += ClientProxy.random.nextInt(2);
                }
                if (i == regen) {
                    y -= 2;
                }
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, POTION_EFFECT_HUD_OVERLAYS, x, y, (float) heartU, (float) (heartV + 18), 9, 9, 32, 32);
                if (absorbRemaining > 0.0F) {
                    if (absorbRemaining == absorb && absorb % 2.0F == 1.0F) {
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, POTION_EFFECT_HUD_OVERLAYS, x, y, (float) (heartU + 9), (float) heartV, 9, 9, 32,
                                32);
                        absorbRemaining -= 1.0F;
                    } else {
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, POTION_EFFECT_HUD_OVERLAYS, x, y, (float) heartU, (float) heartV, 9, 9, 32, 32);
                        absorbRemaining -= 2.0F;
                    }
                } else {
                    if (i * 2 + 1 < health) {
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, POTION_EFFECT_HUD_OVERLAYS, x, y, (float) heartU, (float) heartV, 9, 9, 32, 32);
                    } else if (i * 2 + 1 == health) {
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, POTION_EFFECT_HUD_OVERLAYS, x, y, (float) (heartU + 9), (float) heartV, 9, 9, 32,
                                32);
                    }
                }
            }
            guiGraphics.pose().popMatrix();
        }
    }

    /**
     * Whether AC replaces the vanilla bar for this boss. Callers that can suppress the vanilla draw
     * (NeoForge setCanceled, Fabric's own loop) must do so and call {@link #drawAcBossBar} instead,
     * then advance by a further {@link #AC_BOSS_BAR_INCREMENT_DELTA}.
     */
    public static boolean isAcBossBar(UUID id) {
        if (!ClientProxy.bossBarRenderTypes.containsKey(id)) {
            return false;
        }
        int renderTypeFor = ClientProxy.bossBarRenderTypes.get(id);
        return renderTypeFor == 0;
    }

    public static void drawAcBossBar(GuiGraphicsExtractor guiGraphics, int x, int y, BossEvent bossEvent) {
        int i = guiGraphics.guiWidth();
        int j = y;
        Component component = bossEvent.getName();
        // old 7-arg blit assumed a 256x256 texture
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, BOSS_BAR_HUD_OVERLAYS, x, y, 0F, 0F, 182, 15, 256, 256);
        int progressScaled = (int) (bossEvent.getProgress() * 183.0F);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, BOSS_BAR_HUD_OVERLAYS, x, y, 0F, 15F, progressScaled,
                15, 256, 256);
        Font font = Minecraft.getInstance().font;
        int l = font.width(component);
        int i1 = i / 2 - l / 2;
        int j1 = j - 9;
        Matrix3x2fStack poseStack = guiGraphics.pose();
        poseStack.pushMatrix();
        poseStack.translate(i1, j1);
        // 1.21.1 called Font#drawInBatch8xOutline(text, 0, 0, 0xFF5100, 0x361515, pose, bufferSource, 240).
        // 26.2 has the outline pass as Font#prepare8xTextOutline, but only the world text path consumes it
        // (SubmitNodeCollector#submitText -> TextFeatureRenderer); GuiTextRenderState always goes through
        // Font#prepareText and carries no outline colour, so there is no GUI-side call for it. Reproduce the
        // same 3x3 stamp by hand: eight offset draws in the outline colour, then the fill on top. Offsets are
        // +-1 because that is the standard font's glyph shadow offset, which is what drawInBatch8xOutline
        // stepped by. Shadow is off on every pass, as it was in the original. Both colours are RGB constants
        // with a zero alpha byte, so they must be made opaque or GuiGraphicsExtractor#text drops the draw.
        FormattedCharSequence visualOrder = component.getVisualOrderText();
        int outlineColor = ARGB.opaque(0X361515);
        for (int xo = -1; xo <= 1; ++xo) {
            for (int yo = -1; yo <= 1; ++yo) {
                if (xo != 0 || yo != 0) {
                    guiGraphics.text(font, visualOrder, xo, yo, outlineColor, false);
                }
            }
        }
        guiGraphics.text(font, visualOrder, 0, 0, ARGB.opaque(0XFF5100), false);
        poseStack.popMatrix();
    }
}
