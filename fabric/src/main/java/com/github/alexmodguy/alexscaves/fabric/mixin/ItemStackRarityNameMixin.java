package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.item.ACRarityStyles;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Two of the three places vanilla paints an item name with its rarity colour. NeoForge needs neither: its patched
 * {@code Rarity} takes a {@code UnaryOperator<Style>} and both sites call {@code getRarity().getStyleModifier()},
 * so AC's extended enum constants already carry the real pink and the animated rainbow. Vanilla's {@code Rarity}
 * has only a {@code ChatFormatting}, so on Fabric {@code ACItemRegistry.safeRarity} degrades all four to
 * {@code EPIC} and the colour has to be reapplied here, chosen by item tag.
 *
 * <p>Deliberately not a {@code :common} mixin. Applied on NeoForge it would make the tags a second source of truth
 * beside the enum — a pack editing a tag would then recolour the name on one loader only — and it would overwrite
 * enum-derived styling for stacks the tags say nothing about. The vanilla/patched read even differs
 * ({@code color()} vs {@code getStyleModifier()}), so a redirect-shaped port would match nothing on NeoForge and
 * fail silently under that config's {@code defaultRequire: 0}.</p>
 *
 * <p>{@code @ModifyReturnValue} rather than {@code @Inject} + {@code setReturnValue} so this chains with other
 * mods touching the same names, and the {@code instanceof MutableComponent} guard inside
 * {@link ACRarityStyles#applyTagStyle} means a mod that swaps in some other {@code Component} is left alone.</p>
 */
@Mixin(ItemStack.class)
public class ItemStackRarityNameMixin {

    @ModifyReturnValue(method = "getStyledHoverName()Lnet/minecraft/network/chat/Component;",
            at = @At("RETURN"), require = 1)
    private Component alexscaves$styledHoverNameRarity(Component original) {
        return ACRarityStyles.applyTagStyle((ItemStack) (Object) this, original);
    }

    /**
     * The bracketed chat/toast form. Vanilla only colours it when the stack is non-empty; an empty stack is AIR,
     * which is in none of the four tags, so {@link ACRarityStyles#byTag} declines it anyway.
     */
    @ModifyReturnValue(method = "getDisplayName()Lnet/minecraft/network/chat/Component;",
            at = @At("RETURN"), require = 1)
    private Component alexscaves$displayNameRarity(Component original) {
        return ACRarityStyles.applyTagStyle((ItemStack) (Object) this, original);
    }
}
