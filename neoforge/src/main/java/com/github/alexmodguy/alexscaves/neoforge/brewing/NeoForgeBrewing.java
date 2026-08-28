package com.github.alexmodguy.alexscaves.neoforge.brewing;

import com.github.alexmodguy.alexscaves.server.misc.ACBrewingRecipes;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

/** NeoForge brewing wiring: feeds the event's builder to the shared {@link ACBrewingRecipes} list
 *  (Fabric feeds the same list from FabricPotionBrewingBuilder.BUILD). */
public final class NeoForgeBrewing {
    public static void registerBrewingRecipes(RegisterBrewingRecipesEvent event) {
        ACBrewingRecipes.registerAll(event.getBuilder());
    }
}
