package com.github.alexmodguy.alexscaves.server.item;

import net.minecraft.ChatFormatting;

/**
 * Parameter providers for custom Rarity enum extensions.
 * Used by enumextensions.json to construct custom rarities.
 *
 * 26.2 Rarity constructor: Rarity(int id, String name, ChatFormatting color)
 *   index 0: int id (-1 for modded)
 *   index 1: String name (e.g., "alexscaves:demonic")
 *   index 2: ChatFormatting color
 *
 * NOTE: 26.2 replaced the old UnaryOperator&lt;Style&gt; styleModifier with a flat ChatFormatting color,
 * so the custom SWEET pink (0xFF8ACD) and the animated RAINBOW are approximated with the nearest
 * named ChatFormatting. TODO(26.2): restore custom/animated item-name colors via the new item name styling.
 */
public class ACRarityEnumParams {

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getDemonicRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:demonic";
            case 2 -> ChatFormatting.DARK_RED;
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getNuclearRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:nuclear";
            case 2 -> ChatFormatting.GREEN;
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getSweetRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:sweet";
            case 2 -> ChatFormatting.LIGHT_PURPLE; // TODO(26.2): was custom pink 0xFF8ACD
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }

    @SuppressWarnings("unused") // Referenced by enumextensions.json
    public static Object getRainbowRarityParameter(int idx, Class<?> type) {
        return type.cast(switch (idx) {
            case 0 -> -1;
            case 1 -> "alexscaves:rainbow";
            case 2 -> ChatFormatting.WHITE; // TODO(26.2): was animated HSB rainbow
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        });
    }
}
