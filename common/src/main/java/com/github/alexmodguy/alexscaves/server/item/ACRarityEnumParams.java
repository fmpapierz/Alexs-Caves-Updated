package com.github.alexmodguy.alexscaves.server.item;

import net.minecraft.network.chat.Style;

import java.util.function.UnaryOperator;

/**
 * Parameter providers for AC's custom Rarity enum extensions (NeoForge only; see META-INF/enumextensions.json).
 *
 * <p>NeoForge 26.2 still patches {@code Rarity} with a second constructor
 * {@code Rarity(int id, String name, UnaryOperator<Style> styleModifier)}, and still routes
 * {@code ItemStack#getStyledHoverName}, {@code ItemStack#getDisplayName} and {@code Hud#extractSelectedItemName}
 * through {@code Rarity#getStyleModifier()}. That is what lets SWEET be a pink no {@code ChatFormatting} can
 * express, and RAINBOW animate.</p>
 *
 * <p>An earlier port commit rewrote this file and enumextensions.json onto vanilla's
 * {@code Rarity(int, String, ChatFormatting)} constructor, on the stated grounds that "26.2 replaced the old
 * UnaryOperator styleModifier with a flat ChatFormatting color". <b>That was false for NeoForge</b> — both
 * constructors are present in 26.2.0.7-beta and every consumer still reads the operator — so nothing had been
 * lost to 26.2; the capability was thrown away. Symptom: sweet items showed standard light purple and rainbow
 * items showed plain white.</p>
 *
 * <p>Parameters: index 0 the int id (-1 for modded), 1 the name, 2 the {@code UnaryOperator<Style>}.
 * The colours themselves live in {@link ACRarityStyles} so the Fabric side can reuse them verbatim.</p>
 *
 * <p>Known and pre-existing, also true of upstream AC on 1.21.1: with the operator constructor NeoForge leaves
 * {@code Rarity#color()} as {@code BLACK}, so third-party code calling that deprecated getter renders these names
 * black. No AC code calls it and all three vanilla call sites are patched.</p>
 */
public class ACRarityEnumParams {

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getDemonicRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:demonic";
            case 2 -> (UnaryOperator<Style>) ACRarityStyles.DEMONIC;
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getNuclearRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:nuclear";
            case 2 -> (UnaryOperator<Style>) ACRarityStyles.NUCLEAR;
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getSweetRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:sweet";
            case 2 -> (UnaryOperator<Style>) ACRarityStyles.SWEET;
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getRainbowRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:rainbow";
            case 2 -> (UnaryOperator<Style>) ACRarityStyles.RAINBOW;
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }
}
