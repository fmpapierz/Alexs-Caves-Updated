package com.github.alexmodguy.alexscaves.compat.jei;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

/**
 * The client's view of the server's recipes in 26.2.
 *
 * <p>26.2 removed client-side recipe storage: {@code level.getRecipeManager()} is gone and
 * {@link net.minecraft.client.multiplayer.ClientRecipeContainer} - the client's whole
 * {@link net.minecraft.world.item.crafting.RecipeAccess} - carries only property sets and stonecutter recipes.
 * {@link net.minecraft.client.ClientRecipeBook} only has RecipeDisplayEntries for recipes the player has already
 * unlocked, so it is not a substitute either.
 *
 * <p>The real list arrives over the network, and how it arrives is the one loader-specific piece of the JEI
 * plugin: NeoForge hands out a {@code RecipeMap} on {@code RecipesReceivedEvent}
 * ({@code NeoForgeSyncedRecipes}), Fabric hands out a {@code SynchronizedRecipes} on
 * {@code ClientRecipeSynchronizedEvent} ({@code FabricSyncedRecipes}). Each loader wraps its payload as a
 * {@link RecipesView} and installs it here; the shared plugin only ever reads through the static accessors.
 * Empty until a world is joined, and cleared again on disconnect.
 *
 * <p>CLIENT ONLY - only the JEI plugin and the per-loader listeners touch it.
 */
public final class ACClientSyncedRecipes {

    /** What the JEI plugin needs from the synced recipes, in loader-neutral terms. */
    public interface RecipesView {
        List<RecipeHolder<AbstractCookingRecipe>> cookingRecipes(RecipeType<? extends AbstractCookingRecipe> type);

        RecipeHolder<?> byKey(ResourceKey<Recipe<?>> key);
    }

    private static final RecipesView EMPTY = new RecipesView() {
        @Override
        public List<RecipeHolder<AbstractCookingRecipe>> cookingRecipes(RecipeType<? extends AbstractCookingRecipe> type) {
            return List.of();
        }

        @Override
        public RecipeHolder<?> byKey(ResourceKey<Recipe<?>> key) {
            return null;
        }
    };

    private static volatile RecipesView view = EMPTY;

    private ACClientSyncedRecipes() {
    }

    /** Installed by the per-loader recipes-received listener when a sync arrives. */
    public static void setView(RecipesView newView) {
        view = newView == null ? EMPTY : newView;
    }

    /** Dropped on disconnect, per the loaders' event contracts. */
    public static void clear() {
        view = EMPTY;
    }

    /**
     * Recipes of a cooking type as the client knows them. Empty on a vanilla server, which never sends any -
     * both loaders then deliver an empty sync, and JEI's own smelting categories go empty too.
     */
    public static List<RecipeHolder<AbstractCookingRecipe>> cookingRecipes(RecipeType<? extends AbstractCookingRecipe> type) {
        return view.cookingRecipes(type);
    }

    /** Replaces the removed client-side {@code RecipeManager#byKey}; null when the key was not synced. */
    public static RecipeHolder<?> byKey(ResourceKey<Recipe<?>> recipeKey) {
        return view.byKey(recipeKey);
    }
}
