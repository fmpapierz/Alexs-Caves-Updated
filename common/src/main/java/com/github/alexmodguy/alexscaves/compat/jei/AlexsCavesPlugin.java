package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.gui.SpelunkeryTableScreen;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.blockentity.NuclearFurnaceBlockEntity;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

@JeiPlugin
public class AlexsCavesPlugin implements IModPlugin {
    public static final Identifier MOD = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, AlexsCaves.MODID);
    public static final RecipeType<SpelunkeryTableRecipe> SPELUNKERY_TABLE_RECIPE_TYPE = RecipeType.create(AlexsCaves.MODID, "spelunkery_table", SpelunkeryTableRecipe.class);

    // 26.2: the client only ever sees RecipeHolders, so the JEI type is an IRecipeHolderType.
    // Keep our OWN uid here: IRecipeHolderType.create(vanillaRecipeType) derives the uid from
    // BuiltInRegistries.RECIPE_TYPE, which is "minecraft:blasting" in the default config - that would collide
    // with JEI's own blasting category.
    public static final IRecipeHolderType<AbstractCookingRecipe> NUCLEAR_FURNACE_RECIPE_TYPE =
            IRecipeHolderType.create(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "nuclear_furnace"));

    private static final ResourceKey<Recipe<?>> ALEX_MEAL_RECIPE = ResourceKey.create(Registries.RECIPE,
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "alex_meal"));

    // No constructor wiring: the network-synced recipe view behind ACClientSyncedRecipes is installed by each
    // loader's client init (NeoForgeSyncedRecipes / FabricSyncedRecipes), which runs before any world join.

    @Override
    public Identifier getPluginUid() {
        return MOD;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
        IGuiHelper guiHelper = jeiHelpers.getGuiHelper();
        registration.addRecipeCategories(new SpelunkeryTableRecipeCategory(guiHelper));
        registration.addRecipeCategories(new NuclearFurnaceRecipeCategory(guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(SPELUNKERY_TABLE_RECIPE_TYPE, ACRecipeMaker.createSpelunkeryTableRecipes());
        registration.addRecipes(RecipeTypes.CRAFTING, ACRecipeMaker.createCaveMapRecipes(registration.getVanillaRecipeFactory()));
        // 26.2: RecipeManager#getAllRecipesFor is server-side only. The client's recipes come from each loader's
        // recipes-received sync (NeoForge: RecipesReceivedEvent; Fabric: ClientRecipeSynchronizedEvent) - the
        // same source JEI's own vanilla plugin reads.
        List<RecipeHolder<AbstractCookingRecipe>> nuclearFurnaceRecipes =
                ACClientSyncedRecipes.cookingRecipes(NuclearFurnaceBlockEntity.getRecipeType());
        registration.addRecipes(NUCLEAR_FURNACE_RECIPE_TYPE, nuclearFurnaceRecipes);
    }

    @Override
    public void registerRuntime(IRuntimeRegistration registration) {
        // 26.2: RecipeManager#byKey is server-side only; the synced-recipes view is the client-side equivalent.
        // This is the same RecipeHolder instance JEI registered, so hideRecipes matches it.
        RecipeHolder<?> holder = ACClientSyncedRecipes.byKey(ALEX_MEAL_RECIPE);
        if (holder != null && holder.value() instanceof CraftingRecipe) {
            @SuppressWarnings("unchecked")
            RecipeHolder<CraftingRecipe> craftingHolder = (RecipeHolder<CraftingRecipe>) holder;
            registration.getRecipeManager().hideRecipes(RecipeTypes.CRAFTING, List.of(craftingHolder));
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(SpelunkeryTableScreen.class, new SpelunkeryTableJEIGuiHandler());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ACBlockRegistry.SPELUNKERY_TABLE.get()), SPELUNKERY_TABLE_RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ACBlockRegistry.NUCLEAR_FURNACE_COMPONENT.get()), NUCLEAR_FURNACE_RECIPE_TYPE);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ACItemRegistry.CAVE_TABLET.get(), CaveTabletSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(ACItemRegistry.CAVE_CODEX.get(), CaveTabletSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(ACItemRegistry.JELLY_BEAN.get(), JellyBeanSubtypeInterpreter.INSTANCE);
    }
}
