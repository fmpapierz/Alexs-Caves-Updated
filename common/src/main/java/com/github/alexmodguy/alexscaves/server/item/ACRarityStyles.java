package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.UnaryOperator;

/**
 * The name styles behind AC's four custom rarities, kept out of {@link ACRarityEnumParams} so both loaders can
 * share them.
 *
 * <p>NeoForge feeds these straight into {@code Rarity}'s {@code UnaryOperator<Style>} constructor. The operator is
 * invoked afresh every time an item name is styled — and a tooltip or hotbar name is restyled once per frame —
 * which is what lets {@link #RAINBOW} animate rather than being baked once.</p>
 *
 * <p><b>Fabric reaches them a different way.</b> Vanilla's {@code Rarity} carries only a {@code ChatFormatting} and
 * has no arbitrary-RGB slot, and Fabric has no enum extension, so {@code ACItemRegistry.safeRarity} collapses all
 * four AC rarities to {@code EPIC} there. Fabric therefore restyles the name after the fact, at the three sites
 * vanilla tints one — {@code ItemStack#getStyledHoverName}, {@code ItemStack#getDisplayName} and
 * {@code Hud#extractSelectedItemName} — picking the operator by item tag via {@link #byTag}, so the ~15
 * {@code .rarity(...)} call sites need no edits and packs can move an item between colours.</p>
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

    /**
     * The style AC's item tags ask for, or {@code null} for anything untagged — in which case the caller must
     * leave vanilla's rarity colour exactly as it found it.
     *
     * <p><b>Fabric-only by design.</b> On NeoForge {@code Rarity.getStyleModifier()} already returns these very
     * operators, so calling this there would install a second, competing source of truth for a colour the enum
     * already got right: a pack editing one of the four tags would then change the name on Fabric but not on
     * NeoForge, and any item styled correctly through the enum but absent from the tags would be overridden.</p>
     *
     * <p><b>Known loader divergence.</b> This asks the TAG only, never the stack's {@code minecraft:rarity}
     * component, and its callers apply it at {@code RETURN} — after vanilla has already painted
     * {@code getRarity().color()}. So on Fabric the tag OUTRANKS an explicitly overridden rarity component:
     * {@code /give @s alexscaves:sundae[minecraft:rarity="common"]} still renders AC pink on Fabric, while on
     * NeoForge it renders white, because there the AC enum constant is simply absent from the component and
     * {@code Rarity.COMMON}'s own style modifier wins. Same for a datapack item override. This is intentional
     * for the normal case — an AC item keeps its AC colour through vanilla's enchantment rarity bump, which is
     * exactly what NeoForge does — but the overridden-component case genuinely differs between loaders.</p>
     */
    @Nullable
    public static UnaryOperator<Style> byTag(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ACTagRegistry.DEMONIC_RARITY)) {
            return DEMONIC;
        }
        if (stack.is(ACTagRegistry.NUCLEAR_RARITY)) {
            return NUCLEAR;
        }
        if (stack.is(ACTagRegistry.SWEET_RARITY)) {
            return SWEET;
        }
        if (stack.is(ACTagRegistry.RAINBOW_RARITY)) {
            return RAINBOW;
        }
        return null;
    }

    /**
     * Repaints an already-built item name with {@link #byTag}'s style, or returns it untouched.
     *
     * <p>The operator has to be applied to the component's <i>own</i> style, not to a fresh parent: a child's
     * style wins over its parent's, and vanilla has already written the rarity colour onto this component. Only
     * the colour is replaced, so an italic custom name stays italic.</p>
     */
    public static Component applyTagStyle(ItemStack stack, Component name) {
        UnaryOperator<Style> style = byTag(stack);
        return style != null && name instanceof MutableComponent mutable ? mutable.withStyle(style) : name;
    }

    private ACRarityStyles() {
    }
}
