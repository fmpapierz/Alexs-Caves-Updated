package com.github.alexmodguy.alexscaves.server.recipe;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ACRecipeRegistry {
    public static final DeferredRegister<RecipeType<?>> TYPE_DEF_REG = DeferredRegister.create(Registries.RECIPE_TYPE, AlexsCaves.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> DEF_REG = DeferredRegister.create(Registries.RECIPE_SERIALIZER, AlexsCaves.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<NuclearFurnaceRecipe>> NUCLEAR_FURNACE_TYPE = TYPE_DEF_REG.register("nuclear_furnace", () -> new RecipeType<>() {
    });

    // 26.2 removed SimpleCraftingRecipeSerializer / SimpleCookingSerializer. RecipeSerializer is now a
    // record(MapCodec, StreamCodec); each recipe class must expose a static SERIALIZER built from its
    // MAP_CODEC / STREAM_CODEC (see RepairItemRecipe / SmeltingRecipe for the vanilla pattern).
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RecipeCaveMap>> CAVE_MAP = DEF_REG.register("cave_map", () -> RecipeCaveMap.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<NuclearFurnaceRecipe>> NUCLEAR_FURNACE = DEF_REG.register("nuclear_furnace", () -> NuclearFurnaceRecipe.SERIALIZER);
}
