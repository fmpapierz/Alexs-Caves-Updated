package com.github.alexmodguy.alexscaves.compat.jei;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The client's view of the server's recipes in 26.2.
 *
 * 26.2 removed client-side recipe storage: {@code level.getRecipeManager()} is gone and
 * {@link net.minecraft.client.multiplayer.ClientRecipeContainer} - the client's whole
 * {@link net.minecraft.world.item.crafting.RecipeAccess} - carries only property sets and stonecutter recipes.
 * {@link net.minecraft.client.ClientRecipeBook} only has RecipeDisplayEntries for recipes the player has already
 * unlocked, so it is not a substitute either.
 *
 * The real list arrives over the network and NeoForge hands it out exactly once, as a {@link RecipeMap} on
 * {@link RecipesReceivedEvent}. JEI does the same thing internally (mezz.jei.common.Internal), but that class is
 * not part of the API jars we compile against, so we keep our own copy of the same map instance.
 *
 * CLIENT ONLY - this loads NeoForge client event classes. Only the JEI plugin touches it.
 */
public final class ACClientSyncedRecipes {

    private static volatile RecipeMap synced = RecipeMap.EMPTY;
    private static boolean registered;

    private ACClientSyncedRecipes() {
    }

    /**
     * Called from the JEI plugin constructor. JEI reflectively instantiates plugins while mods are still loading
     * (mezz.jei.neoforge.startup.ForgePluginFinder, from the JustEnoughItemsClient constructor), so this always
     * runs long before the first world join.
     */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        // HIGH matters: JEI's StartEventObserver listens to this same event at LOWEST and starts JEI - and so calls
        // IModPlugin#registerRecipes - from inside that dispatch. Our cache has to be filled before it does.
        // (JEI's own Internal.setClientSyncedRecipes listener sits at NORMAL, so HIGH beats both.)
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RecipesReceivedEvent.class,
                event -> synced = event.getRecipeMap());
        // The event javadoc asks us to drop the data on disconnect.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class,
                event -> synced = RecipeMap.EMPTY);
    }

    /**
     * Recipes of a cooking type as the client knows them. Empty on a vanilla server, which never sends any -
     * NeoForge posts an explicitly empty RecipeMap in that case, and JEI's own smelting categories go empty too.
     */
    public static List<RecipeHolder<AbstractCookingRecipe>> cookingRecipes(RecipeType<? extends AbstractCookingRecipe> type) {
        @SuppressWarnings("unchecked")
        RecipeType<AbstractCookingRecipe> erased = (RecipeType<AbstractCookingRecipe>) (RecipeType<?>) type;
        return List.copyOf(synced.<SingleRecipeInput, AbstractCookingRecipe>byType(erased));
    }

    /** Replaces the removed client-side {@code RecipeManager#byKey}. */
    public static @Nullable RecipeHolder<?> byKey(ResourceKey<Recipe<?>> recipeKey) {
        return synced.byKey(recipeKey);
    }
}
