package com.github.alexmodguy.alexscaves.server.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

import java.util.function.UnaryOperator;

/**
 * The name styles behind AC's four custom rarities, kept out of {@link ACRarityEnumParams} so both loaders can
 * share them.
 *
 * <p>NeoForge feeds these straight into {@code Rarity}'s {@code UnaryOperator<Style>} constructor. The operator is
 * invoked afresh every time an item name is styled — and a tooltip or hotbar name is restyled once per frame —
 * which is what lets {@link #RAINBOW} animate rather than being baked once.</p>
 *
 * <p><b>Fabric cannot use these yet.</b> Vanilla's {@code Rarity} carries only a {@code ChatFormatting} and has no
 * arbitrary-RGB slot, and Fabric has no enum extension, so {@code ACItemRegistry.safeRarity} collapses all four AC
 * rarities to {@code EPIC} there. Giving Fabric the real colours means mirroring NeoForge's patch with mixins at
 * the three sites vanilla tints an item name — {@code ItemStack#getStyledHoverName},
 * {@code ItemStack#getDisplayName} and {@code Hud#extractSelectedItemName} — driven off item tags so the ~15
 * {@code .rarity(...)} call sites need no edits. Not done yet; see RENDER_BACKLOG.md.</p>
 */
public final class ACRarityStyles {

    public static final UnaryOperator<Style> DEMONIC = style -> style.withColor(ChatFormatting.DARK_RED);
    public static final UnaryOperator<Style> NUCLEAR = style -> style.withColor(ChatFormatting.GREEN);
    /** A custom pink no ChatFormatting can express — the whole reason the operator constructor matters. */
    public static final UnaryOperator<Style> SWEET = style -> style.withColor(0xFF8ACD);
    /**
     * Re-evaluated on every call, and the name is restyled once per frame, so this genuinely animates.
     * Five seconds per cycle. {@code Mth.hsvToRgb} returns alpha 0 and {@code TextColor} masks to 24 bits, so
     * this matches the 1.21.1 {@code java.awt.Color.HSBtoRGB} original without pulling in {@code java.desktop}.
     */
    public static final UnaryOperator<Style> RAINBOW =
            style -> style.withColor(Mth.hsvToRgb((System.currentTimeMillis() % 5000L) / 5000.0F, 1.0F, 1.0F));

    private ACRarityStyles() {
    }
}
