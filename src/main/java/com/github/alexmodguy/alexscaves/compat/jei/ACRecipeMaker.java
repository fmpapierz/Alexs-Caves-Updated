package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.CaveInfoItem;
import com.github.alexmodguy.alexscaves.server.item.CaveMapItem;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ACRecipeMaker {

    public static List<RecipeHolder<CraftingRecipe>> createCaveMapRecipes() {
        String group = "jei.cave_map";
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (ResourceKey<Biome> biome : ACBiomeRegistry.ALEXS_CAVES_BIOMES) {
            ItemStack scroll = CaveInfoItem.create(ACItemRegistry.CAVE_CODEX.get(), biome);
            ItemStack map = CaveMapItem.createMap(biome);
            Identifier id = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "jei.cave_map_" + biome.identifier().getPath());
            ResourceKey<Recipe<?>> recipeKey = ResourceKey.create(Registries.RECIPE, id);
            Ingredient paper = Ingredient.of(Items.PAPER);
            // 26.2: Ingredient.of(ItemStack) removed. Build a single-item ingredient from the stack's item.
            // TODO(jei): scroll subtype (CAVE_BIOME component) is lost here; JEI uses the item-level ingredient only.
            Ingredient scrollIngredient = Ingredient.of(scroll.getItem());

            // 26.2: ShapedRecipe uses ShapedRecipePattern + Recipe.CommonInfo / CraftingRecipe.CraftingBookInfo + ItemStackTemplate
            // Create a pattern with key mappings
            Map<Character, Ingredient> key = Map.of(
                'P', paper,
                'S', scrollIngredient
            );
            // Pattern: PPP, PSP, PPP
            ShapedRecipePattern pattern = ShapedRecipePattern.of(key, "PPP", "PSP", "PPP");
            ShapedRecipe shapedRecipe = new ShapedRecipe(
                new Recipe.CommonInfo(true),
                new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, group),
                pattern,
                ItemStackTemplate.fromStack(map)
            );
            recipes.add(new RecipeHolder<CraftingRecipe>(recipeKey, shapedRecipe));
        }
        return recipes;
    }

    public static List<SpelunkeryTableRecipe> createSpelunkeryTableRecipes() {
        List<SpelunkeryTableRecipe> recipes = new ArrayList<>();
        ACBiomeRegistry.ALEXS_CAVES_BIOMES.forEach(biomeResourceKey -> recipes.add(new SpelunkeryTableRecipe(biomeResourceKey)));
        return recipes;
    }

}
