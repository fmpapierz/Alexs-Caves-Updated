package com.github.alexmodguy.alexscaves.server.recipe;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class ACRecipeRegistry {
    public static final RegistrationProvider<RecipeType<?>> TYPE_DEF_REG = Registration.create(Registries.RECIPE_TYPE, AlexsCaves.MODID);
    public static final RegistrationProvider<RecipeSerializer<?>> DEF_REG = Registration.create(Registries.RECIPE_SERIALIZER, AlexsCaves.MODID);

    public static final RegistryObject<RecipeType<?>, RecipeType<NuclearFurnaceRecipe>> NUCLEAR_FURNACE_TYPE = TYPE_DEF_REG.register("nuclear_furnace", () -> new RecipeType<>() {
    });

    // 26.2 removed SimpleCraftingRecipeSerializer / SimpleCookingSerializer. RecipeSerializer is now a
    // record(MapCodec, StreamCodec); each recipe class must expose a static SERIALIZER built from its
    // MAP_CODEC / STREAM_CODEC (see RepairItemRecipe / SmeltingRecipe for the vanilla pattern).
    public static final RegistryObject<RecipeSerializer<?>, RecipeSerializer<RecipeCaveMap>> CAVE_MAP = DEF_REG.register("cave_map", () -> RecipeCaveMap.SERIALIZER);
    public static final RegistryObject<RecipeSerializer<?>, RecipeSerializer<NuclearFurnaceRecipe>> NUCLEAR_FURNACE = DEF_REG.register("nuclear_furnace", () -> NuclearFurnaceRecipe.SERIALIZER);
}
