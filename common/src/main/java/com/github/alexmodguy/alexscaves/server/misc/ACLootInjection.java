package com.github.alexmodguy.alexscaves.server.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * The loader-agnostic half of AC's chest/archaeology loot injection: cave tablets in structure loot and the
 * underground-cabin explorer map in mineshaft chests. NeoForge reaches this through its two global loot
 * modifiers ({@code CaveTabletLootModifier} / {@code CabinMapLootModifier}, driven by the
 * {@code data/alexscaves/loot_modifiers} JSONs); Fabric reaches it through fabric-api's
 * {@code LootTableEvents.MODIFY_DROPS} with the same table-to-biome mapping ({@code FabricLootInjection}).
 */
public final class ACLootInjection {

    private ACLootInjection() {
    }

    /**
     * Rolls the configured chance for the given cave biome's tablet and appends it to the generated loot.
     * With {@code replace} (the archaeology tables of the primordial caves), a successful roll replaces the
     * generated loot entirely — the brushed item IS the tablet.
     */
    public static void appendCaveTablet(ResourceKey<Biome> biome, boolean replace, List<ItemStack> loot, LootContext context) {
        if (context.getRandom().nextFloat() < tabletChance(biome)) {
            if (replace) {
                loot.clear();
            }
            loot.add(createTablet(biome));
        }
    }

    /**
     * Rolls the configured chance for an underground-cabin explorer map and appends it to the generated loot,
     * locating the nearest cabin from the chest's position (requires the ORIGIN loot parameter).
     */
    public static void appendCabinMap(List<ItemStack> loot, LootContext context) {
        if (context.getRandom().nextFloat() < AlexsCaves.COMMON_CONFIG.cabinMapLootChance.get().floatValue()
                && context.hasParameter(LootContextParams.ORIGIN)) {
            ServerLevel serverlevel = context.getLevel();
            BlockPos chestPos = BlockPos.containing(context.getParameter(LootContextParams.ORIGIN));
            BlockPos blockpos = serverlevel.findNearestMapStructure(ACTagRegistry.ON_UNDERGROUND_CABIN_MAPS, chestPos, 100, true);
            if (blockpos != null) {
                ItemStack itemstack = MapItem.create(serverlevel, blockpos.getX(), blockpos.getZ(), (byte) 2, true, true);
                MapItem.renderBiomePreviewMap(serverlevel, itemstack);
                MapItemSavedData.addTargetDecoration(itemstack, blockpos, "+", ACVanillaMapUtil.getUndergroundCabinDecoration());
                itemstack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.alexscaves.underground_cabin_explorer_map"));
                loot.add(itemstack);
            }
        }
    }

    private static float tabletChance(ResourceKey<Biome> biome) {
        if (biome == null || BiomeGenerationConfig.isBiomeDisabledCompletely(biome)) {
            return 0F;
        }
        if (biome.equals(ACBiomeRegistry.MAGNETIC_CAVES)) {
            return AlexsCaves.COMMON_CONFIG.magneticTabletLootChance.get().floatValue();
        }
        if (biome.equals(ACBiomeRegistry.PRIMORDIAL_CAVES)) {
            return AlexsCaves.COMMON_CONFIG.primordialTabletLootChance.get().floatValue();
        }
        if (biome.equals(ACBiomeRegistry.TOXIC_CAVES)) {
            return AlexsCaves.COMMON_CONFIG.toxicTabletLootChance.get().floatValue();
        }
        if (biome.equals(ACBiomeRegistry.ABYSSAL_CHASM)) {
            return AlexsCaves.COMMON_CONFIG.abyssalTabletLootChance.get().floatValue();
        }
        if (biome.equals(ACBiomeRegistry.FORLORN_HOLLOWS)) {
            return AlexsCaves.COMMON_CONFIG.forlornTabletLootChance.get().floatValue();
        }
        if (biome.equals(ACBiomeRegistry.CANDY_CAVITY)) {
            return AlexsCaves.COMMON_CONFIG.candyTabletLootChance.get().floatValue();
        }
        return 0F;
    }

    private static ItemStack createTablet(ResourceKey<Biome> biome) {
        CompoundTag tag = new CompoundTag();
        ResourceKey<Biome> key = biome == null ? ACBiomeRegistry.MAGNETIC_CAVES : biome;
        tag.putString("CaveBiome", key.identifier().toString());
        ItemStack stack = new ItemStack(ACItemRegistry.CAVE_TABLET.get());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }
}
