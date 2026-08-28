package com.github.alexmodguy.alexscaves.fabric.brewing;

import com.github.alexmodguy.alexscaves.server.misc.ACBrewingRecipes;
import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;

/**
 * Fabric brewing wiring. fabric-content-registries fires {@link FabricPotionBrewingBuilder#BUILD} whenever the
 * vanilla {@code PotionBrewing.Builder} is (re)built — world load and datapack reload — which is the same window
 * NeoForge's {@code RegisterBrewingRecipesEvent} covers. The recipe list itself is the shared
 * {@link ACBrewingRecipes}, called with the vanilla builder both loaders expose.
 */
public final class FabricBrewing {

    private FabricBrewing() {
    }

    public static void register() {
        FabricPotionBrewingBuilder.BUILD.register(ACBrewingRecipes::registerAll);
    }
}
