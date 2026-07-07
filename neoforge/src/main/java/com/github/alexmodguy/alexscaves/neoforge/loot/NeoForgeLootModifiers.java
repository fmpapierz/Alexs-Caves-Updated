package com.github.alexmodguy.alexscaves.neoforge.loot;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.misc.CabinMapLootModifier;
import com.github.alexmodguy.alexscaves.server.misc.CaveTabletLootModifier;
import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** NeoForge-only Global Loot Modifier serializers (no Fabric equivalent; Fabric uses loot-table events instead). */
public class NeoForgeLootModifiers {

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> GLM_DEF_REG =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, AlexsCaves.MODID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<? extends IGlobalLootModifier>> CAVE_TABLET =
            GLM_DEF_REG.register("cave_tablet", () -> CaveTabletLootModifier.CODEC);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<? extends IGlobalLootModifier>> CABIN_MAP =
            GLM_DEF_REG.register("cabin_map", () -> CabinMapLootModifier.CODEC);

    public static void register(IEventBus bus) {
        GLM_DEF_REG.register(bus);
    }
}
