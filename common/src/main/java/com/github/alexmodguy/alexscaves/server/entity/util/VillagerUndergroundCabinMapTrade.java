package com.github.alexmodguy.alexscaves.server.entity.util;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.trading.VillagerTrade;

/**
 * The two underground-cabin explorer-map trades: one on a level-2 cartographer, one on a wandering trader.
 *
 * <p>Villager trades are fully data-driven in 26.2 — a {@code VillagerTrade} is a datapack registry entry and a
 * profession's offers come from the {@code minecraft:<profession>/level_n} trade tags — so the trades themselves
 * are JSON ({@code data/alexscaves/villager_trade/*}, added to the vanilla tags), and 1.20.1's Java offer builder
 * is now the {@code minecraft:exploration_map} loot function inside them, with the same 100-chunk search radius,
 * zoom 2 and {@code alexscaves:underground_cabin} marker it used to apply by hand.
 *
 * <p>What data cannot express is the config, so that is what is left here: {@code AbstractVillagerMixin} asks
 * {@link #isEnabled} before a trade set is rolled and drops whichever of these two the server has turned off.
 */
public final class VillagerUndergroundCabinMapTrade {

    public static final ResourceKey<VillagerTrade> CARTOGRAPHER = key("cartographer_underground_cabin_map");
    public static final ResourceKey<VillagerTrade> WANDERING_TRADER = key("wandering_trader_underground_cabin_map");

    private VillagerUndergroundCabinMapTrade() {
    }

    private static ResourceKey<VillagerTrade> key(String name) {
        return ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name));
    }

    /** False only for one of AC's two cabin-map trades that the server config has disabled. */
    public static boolean isEnabled(Holder<VillagerTrade> trade) {
        ResourceKey<VillagerTrade> key = trade.unwrapKey().orElse(null);
        if (key == null) {
            return true;
        }
        if (key.equals(CARTOGRAPHER)) {
            return AlexsCaves.COMMON_CONFIG.cartographersSellCabinMaps.get();
        }
        if (key.equals(WANDERING_TRADER)) {
            return AlexsCaves.COMMON_CONFIG.wanderingTradersSellCabinMaps.get();
        }
        return true;
    }
}
