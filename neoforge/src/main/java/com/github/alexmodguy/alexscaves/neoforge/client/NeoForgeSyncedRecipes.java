package com.github.alexmodguy.alexscaves.neoforge.client;

import com.github.alexmodguy.alexscaves.compat.jei.ACClientSyncedRecipes;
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

import java.util.List;

/**
 * NeoForge's feed for the shared {@link ACClientSyncedRecipes}: NeoForge posts the network-synced
 * {@link RecipeMap} exactly once per join on {@link RecipesReceivedEvent}. JEI does the same thing internally
 * (mezz.jei.common.Internal), but that class is not part of the API jars we compile against.
 *
 * <p>Registered from the mod constructor on the client dist, well before the first world join.
 * CLIENT ONLY - this loads NeoForge client event classes.
 */
public final class NeoForgeSyncedRecipes {

    private NeoForgeSyncedRecipes() {
    }

    public static void register() {
        // HIGH matters: JEI's StartEventObserver listens to this same event at LOWEST and starts JEI - and so calls
        // IModPlugin#registerRecipes - from inside that dispatch. Our view has to be installed before it does.
        // (JEI's own Internal.setClientSyncedRecipes listener sits at NORMAL, so HIGH beats both.)
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RecipesReceivedEvent.class,
                event -> ACClientSyncedRecipes.setView(new RecipeMapView(event.getRecipeMap())));
        // The event javadoc asks us to drop the data on disconnect.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class,
                event -> ACClientSyncedRecipes.clear());
    }

    private record RecipeMapView(RecipeMap map) implements ACClientSyncedRecipes.RecipesView {
        @Override
        public List<RecipeHolder<AbstractCookingRecipe>> cookingRecipes(RecipeType<? extends AbstractCookingRecipe> type) {
            @SuppressWarnings("unchecked")
            RecipeType<AbstractCookingRecipe> erased = (RecipeType<AbstractCookingRecipe>) (RecipeType<?>) type;
            return List.copyOf(map.<SingleRecipeInput, AbstractCookingRecipe>byType(erased));
        }

        @Override
        public RecipeHolder<?> byKey(ResourceKey<Recipe<?>> key) {
            return map.byKey(key);
        }
    }
}
