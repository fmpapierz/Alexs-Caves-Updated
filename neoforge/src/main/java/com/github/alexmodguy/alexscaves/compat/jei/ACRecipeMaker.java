package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.CaveInfoItem;
import com.github.alexmodguy.alexscaves.server.item.CaveMapItem;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.List;

public class ACRecipeMaker {

    public static List<RecipeHolder<CraftingRecipe>> createCaveMapRecipes(IVanillaRecipeFactory recipeFactory) {
        String group = "jei.cave_map";
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (ResourceKey<Biome> biome : ACBiomeRegistry.ALEXS_CAVES_BIOMES) {
            ItemStack scroll = CaveInfoItem.create(ACItemRegistry.CAVE_CODEX.get(), biome);
            ItemStack map = CaveMapItem.createMap(biome);
            Identifier id = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "jei.cave_map_" + biome.identifier().getPath());
            ResourceKey<Recipe<?>> recipeKey = ResourceKey.create(Registries.RECIPE, id);
            // 26.2: an Ingredient is a bare HolderSet<Item> and structurally cannot carry a component, so a plain
            // ShapedRecipe would drop the codex's CAVE_BIOME. JEI's shaped-recipe builder takes a SlotDisplay
            // alongside each Ingredient, and a SlotDisplay does carry the whole stack - so the crafting grid shows
            // the right biome codex again. JeiShapedRecipe#display() emits a ShapedCraftingRecipeDisplay carrying
            // those SlotDisplays, which is exactly what JEI's CraftingCategoryExtension reads back.
            CraftingRecipe recipe = recipeFactory
                    .createShapedRecipeBuilder(CraftingBookCategory.MISC,
                            new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromStack(map)))
                    .group(group)
                    .define('P', Ingredient.of(Items.PAPER))
                    .define('S', Ingredient.of(scroll.getItem()),
                            new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromStack(scroll)))
                    .pattern("PPP")
                    .pattern("PSP")
                    .pattern("PPP")
                    .build();
            recipes.add(new RecipeHolder<>(recipeKey, recipe));
        }
        return recipes;
    }

    public static List<SpelunkeryTableRecipe> createSpelunkeryTableRecipes() {
        List<SpelunkeryTableRecipe> recipes = new ArrayList<>();
        ACBiomeRegistry.ALEXS_CAVES_BIOMES.forEach(biomeResourceKey -> recipes.add(new SpelunkeryTableRecipe(biomeResourceKey)));
        return recipes;
    }

}
