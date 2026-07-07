package com.github.alexmodguy.alexscaves.server.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

/**
 * Loot functions + loot-table keys (loader-agnostic). The NeoForge-only Global Loot Modifiers live in
 * {@code com.github.alexmodguy.alexscaves.neoforge.loot.NeoForgeLootModifiers}.
 */
public class ACLootTableRegistry {

    public static final RegistrationProvider<MapCodec<? extends LootItemFunction>> LOOT_FUNCTION_DEF_REG =
            Registration.create(Registries.LOOT_FUNCTION_TYPE, AlexsCaves.MODID);

    public static final RegistryObject<MapCodec<? extends LootItemFunction>, MapCodec<GummyColorLootFunction>> GUMMY_COLORS_LOOT_FUNCTION =
            LOOT_FUNCTION_DEF_REG.register("gummy_colors", () -> GummyColorLootFunction.CODEC);

    public static final ResourceKey<LootTable> ABYSSAL_RUINS_CHEST = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "chests/abyssal_ruins"));
    public static final ResourceKey<LootTable> WITCH_HUT_CHEST = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "chests/witch_hut"));
    public static final ResourceKey<LootTable> LICOWITCH_TOWER_CHEST = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "chests/licowitch_tower"));
    public static final ResourceKey<LootTable> SECRET_LICOWITCH_TOWER_CHEST = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "chests/licowitch_tower_secret"));
    public static final ResourceKey<LootTable> GINGERBREAD_TOWN_CHEST = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "chests/gingerbread_town"));
}
