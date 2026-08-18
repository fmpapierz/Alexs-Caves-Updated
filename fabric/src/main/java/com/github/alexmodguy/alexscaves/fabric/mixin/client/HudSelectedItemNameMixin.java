package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.server.item.ACRarityStyles;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.UnaryOperator;

/**
 * The third rarity-tinted name: the one that floats above the hotbar when you switch items. Unlike the two
 * {@code ItemStack} sites this one keeps its component in a local, so there is no return value to modify —
 * {@code extractSelectedItemName} builds {@code str} and hands it straight to {@code textWithBackdrop}.
 *
 * <p>{@code @At("STORE")} in implicit mode on purpose: verified against the 26.2 vanilla sources, {@code str} is
 * the method's only {@code MutableComponent} local — the italic line mutates it, it does not store a second one —
 * so there is exactly one matching store and no {@code ordinal} is needed. An {@code ordinal} would be worse here:
 * it would silently slide onto the wrong component if MC ever reorders the method, whereas the implicit form is
 * pinned to the type. The store fires before the custom-name italic is added, and the operator only replaces the
 * colour, so an italic renamed item stays italic. If a future MC does add a second {@code MutableComponent} local,
 * re-check this injection by hand.</p>
 *
 * <p>Fabric-only for the same reason as {@code ItemStackRarityNameMixin}: NeoForge's patched Hud already reads
 * {@code getRarity().getStyleModifier()}.</p>
 */
@Mixin(Hud.class)
public class HudSelectedItemNameMixin {

    @Shadow
    private ItemStack lastToolHighlight;

    @ModifyVariable(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("STORE"), require = 1)
    private MutableComponent alexscaves$selectedItemNameRarity(MutableComponent name) {
        UnaryOperator<Style> style = ACRarityStyles.byTag(this.lastToolHighlight);
        return style == null ? name : name.withStyle(style);
    }
}
