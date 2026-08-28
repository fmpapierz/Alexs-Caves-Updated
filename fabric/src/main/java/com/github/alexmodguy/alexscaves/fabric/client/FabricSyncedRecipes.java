package com.github.alexmodguy.alexscaves.fabric.client;

import com.github.alexmodguy.alexscaves.compat.jei.ACClientSyncedRecipes;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

/**
 * Fabric's feed for the shared {@link ACClientSyncedRecipes}: fabric-api's opt-in recipe sync delivers a
 * {@link SynchronizedRecipes} on {@link ClientRecipeSynchronizedEvent} once per join (the serializers AC asks
 * to have synced are registered in {@code AlexsCavesFabric} when JEI is installed; JEI registers the vanilla
 * ones it needs itself). Registered from the client entrypoint, well before the first world join.
 */
public final class FabricSyncedRecipes {

    private FabricSyncedRecipes() {
    }

    public static void register() {
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) ->
                ACClientSyncedRecipes.setView(new SynchronizedView(recipes)));
        // Mirror NeoForge's LoggingOut handling: drop the data once the connection is gone.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACClientSyncedRecipes.clear());
    }

    private record SynchronizedView(SynchronizedRecipes recipes) implements ACClientSyncedRecipes.RecipesView {
        @Override
        public List<RecipeHolder<AbstractCookingRecipe>> cookingRecipes(RecipeType<? extends AbstractCookingRecipe> type) {
            @SuppressWarnings("unchecked")
            RecipeType<AbstractCookingRecipe> erased = (RecipeType<AbstractCookingRecipe>) (RecipeType<?>) type;
            return List.copyOf(recipes.getAllOfType(erased));
        }

        @Override
        public RecipeHolder<?> byKey(ResourceKey<Recipe<?>> key) {
            return recipes.get(key);
        }
    }
}
