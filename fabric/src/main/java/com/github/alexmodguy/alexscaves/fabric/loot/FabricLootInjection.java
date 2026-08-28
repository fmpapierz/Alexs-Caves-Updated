package com.github.alexmodguy.alexscaves.fabric.loot;

import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACLootInjection;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.util.HashMap;
import java.util.Map;

/**
 * Fabric chest/archaeology loot injection. NeoForge drives {@code ACLootInjection} through its two global loot
 * modifiers configured by the {@code data/alexscaves/loot_modifiers/*.json} files; Fabric has no GLM system, so
 * this mirrors those JSONs' targets ({@code neoforge:loot_table_id} conditions, OR-combined by the modifier
 * classes) as a table-id map and applies the same shared logic from fabric-api's drop-time loot event.
 * {@code LootTableEvents.MODIFY_DROPS} is the drop-time hook (the load-time MODIFY event cannot express the
 * primordial tables' replace-with-chance semantics or the cabin map's runtime structure lookup).
 */
public final class FabricLootInjection {

    private record TabletTarget(ResourceKey<Biome> biome, boolean replace) {
    }

    /** Mirror of the six cave_tablet_*.json loot modifiers: loot table id -> (cave biome, replace). */
    private static final Map<Identifier, TabletTarget> TABLET_TABLES = createTabletTables();

    /** Mirror of cabin_map.json's single target table. */
    private static final Identifier CABIN_MAP_TABLE = Identifier.fromNamespaceAndPath("minecraft", "chests/abandoned_mineshaft");

    private FabricLootInjection() {
    }

    public static void register() {
        LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> holder.unwrapKey().ifPresent(key -> {
            Identifier tableId = key.identifier();
            TabletTarget target = TABLET_TABLES.get(tableId);
            if (target != null) {
                ACLootInjection.appendCaveTablet(target.biome(), target.replace(), drops, context);
            }
            if (CABIN_MAP_TABLE.equals(tableId)) {
                ACLootInjection.appendCabinMap(drops, context);
            }
        }));
    }

    private static Map<Identifier, TabletTarget> createTabletTables() {
        Map<Identifier, TabletTarget> map = new HashMap<>();
        // cave_tablet_abyssal_chasm.json
        putTablet(map, "minecraft", "chests/underwater_ruin_big", ACBiomeRegistry.ABYSSAL_CHASM, false);
        putTablet(map, "minecraft", "chests/underwater_ruin_small", ACBiomeRegistry.ABYSSAL_CHASM, false);
        putTablet(map, "minecraft", "chests/buried_treasure", ACBiomeRegistry.ABYSSAL_CHASM, false);
        // cave_tablet_candy_cavity.json
        putTablet(map, "alexscaves", "chests/witch_hut", ACBiomeRegistry.CANDY_CAVITY, false);
        putTablet(map, "betterwitchhuts", "chests/hut_0", ACBiomeRegistry.CANDY_CAVITY, false);
        putTablet(map, "nova_structures", "chests/mangrove_witchhud", ACBiomeRegistry.CANDY_CAVITY, false);
        // cave_tablet_forlorn_hollows.json
        putTablet(map, "minecraft", "chests/woodland_mansion", ACBiomeRegistry.FORLORN_HOLLOWS, false);
        // cave_tablet_magnetic_caves.json
        putTablet(map, "minecraft", "chests/bastion_treasure", ACBiomeRegistry.MAGNETIC_CAVES, false);
        putTablet(map, "minecraft", "chests/bastion_other", ACBiomeRegistry.MAGNETIC_CAVES, false);
        putTablet(map, "minecraft", "chests/bastion_bridge", ACBiomeRegistry.MAGNETIC_CAVES, false);
        // cave_tablet_primordial_caves.json (replace: the brushed item IS the tablet on a successful roll)
        putTablet(map, "minecraft", "archaeology/desert_well", ACBiomeRegistry.PRIMORDIAL_CAVES, true);
        putTablet(map, "minecraft", "archaeology/desert_pyramid", ACBiomeRegistry.PRIMORDIAL_CAVES, true);
        putTablet(map, "minecraft", "archaeology/trail_ruins_rare", ACBiomeRegistry.PRIMORDIAL_CAVES, true);
        putTablet(map, "minecraft", "archaeology/ocean_ruin_warm", ACBiomeRegistry.PRIMORDIAL_CAVES, true);
        putTablet(map, "minecraft", "archaeology/ocean_ruin_cold", ACBiomeRegistry.PRIMORDIAL_CAVES, true);
        // cave_tablet_toxic_caves.json
        putTablet(map, "minecraft", "chests/jungle_temple", ACBiomeRegistry.TOXIC_CAVES, false);
        return map;
    }

    private static void putTablet(Map<Identifier, TabletTarget> map, String namespace, String path,
                                  ResourceKey<Biome> biome, boolean replace) {
        map.put(Identifier.fromNamespaceAndPath(namespace, path), new TabletTarget(biome, replace));
    }
}
