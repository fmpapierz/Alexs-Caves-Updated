package com.github.alexmodguy.alexscaves.server.misc;

import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;

/**
 * AC's eleven brewing-stand mixes, loader-agnostic. Both loaders hand their {@link PotionBrewing.Builder} here:
 * NeoForge from {@code RegisterBrewingRecipesEvent} ({@code NeoForgeBrewing}), Fabric from content-registries'
 * {@code FabricPotionBrewingBuilder.BUILD} ({@code FabricBrewing}). {@code addMix} is vanilla API on the builder,
 * so the recipe list itself needs nothing loader-specific.
 */
public final class ACBrewingRecipes {

    private ACBrewingRecipes() {
    }

    public static void registerAll(PotionBrewing.Builder builder) {
        builder.addMix(Potions.AWKWARD, ACItemRegistry.FERROUSLIME_BALL.get(), ACEffectRegistry.MAGNETIZING_POTION.asHolder());
        builder.addMix(ACEffectRegistry.MAGNETIZING_POTION.asHolder(), Items.REDSTONE, ACEffectRegistry.LONG_MAGNETIZING_POTION.asHolder());
        builder.addMix(Potions.AWKWARD, ACItemRegistry.LANTERNFISH.get(), ACEffectRegistry.DEEPSIGHT_POTION.asHolder());
        builder.addMix(ACEffectRegistry.DEEPSIGHT_POTION.asHolder(), Items.REDSTONE, ACEffectRegistry.LONG_DEEPSIGHT_POTION.asHolder());
        builder.addMix(Potions.AWKWARD, ACItemRegistry.BIOLUMINESSCENCE.get(), ACEffectRegistry.GLOWING_POTION.asHolder());
        builder.addMix(ACEffectRegistry.GLOWING_POTION.asHolder(), Items.REDSTONE, ACEffectRegistry.LONG_GLOWING_POTION.asHolder());
        builder.addMix(Potions.AWKWARD, ACItemRegistry.CORRODENT_TEETH.get(), ACEffectRegistry.HASTE_POTION.asHolder());
        builder.addMix(ACEffectRegistry.HASTE_POTION.asHolder(), Items.REDSTONE, ACEffectRegistry.LONG_HASTE_POTION.asHolder());
        builder.addMix(ACEffectRegistry.HASTE_POTION.asHolder(), Items.GLOWSTONE_DUST, ACEffectRegistry.STRONG_HASTE_POTION.asHolder());
        builder.addMix(Potions.STRONG_SWIFTNESS, ACItemRegistry.SWEET_TOOTH.get(), ACEffectRegistry.SUGAR_RUSH_POTION.asHolder());
        builder.addMix(ACEffectRegistry.SUGAR_RUSH_POTION.asHolder(), Items.REDSTONE, ACEffectRegistry.LONG_SUGAR_RUSH_POTION.asHolder());
    }
}
