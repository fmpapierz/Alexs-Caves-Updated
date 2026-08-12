package com.github.alexmodguy.alexscaves.server.config;

import com.github.alexmodguy.alexscaves.platform.services.IConfigBuilder;

import java.util.function.Supplier;

/**
 * Common server/general config. Values are declared against a loader-agnostic {@link IConfigBuilder} and exposed
 * as {@link Supplier}s so read sites ({@code AlexsCaves.COMMON_CONFIG.x.get()}) are identical on every loader.
 */
public class ACServerConfig {

    public final Supplier<Double> caveBiomeMeanWidth;
    public final Supplier<Integer> caveBiomeMeanSeparation;
    public final Supplier<Double> caveBiomeWidthRandomness;
    public final Supplier<Double> caveBiomeSpacingRandomness;
    public final Supplier<Integer> caveBiomeLocateRadius;
    public final Supplier<Boolean> warnGenerationIncompatibility;
    public final Supplier<Double> caveCreatureSpawnCountModifier;
    public final Supplier<Integer> pathfindingThreads;
    public final Supplier<Integer> nucleeperFuseTime;
    public final Supplier<Double> luxtructosaurusBlockDropChance;
    public final Supplier<Integer> atlatitanMaxExplosionResistance;
    public final Supplier<Boolean> devastatingTremorzillaBeam;
    public final Supplier<Double> drownedDivingGearSpawnChance;
    public final Supplier<Boolean> watcherPossession;
    public final Supplier<Integer> watcherPossessionCooldown;
    public final Supplier<Boolean> walkingOnMagnets;
    public final Supplier<Integer> amberMonolithMeanTime;
    public final Supplier<Boolean> nuclearFurnaceBlastingOnly;
    public final Supplier<Boolean> nuclearFurnaceCustomType;
    public final Supplier<Boolean> onlyOneResearchNeeded;
    public final Supplier<Integer> caveMapSearchAttempts;
    public final Supplier<Integer> caveMapSearchWidth;
    public final Supplier<Integer> nukeMaxBlockExplosionResistance;
    public final Supplier<Boolean> nukesSpawnItemDrops;
    public final Supplier<Double> nukeExplosionSizeModifier;
    public final Supplier<Boolean> totemOfPossessionPlayers;
    public final Supplier<Integer> darknessCloakChargeTime;
    public final Supplier<Integer> darknessCloakFlightTime;
    public final Supplier<Boolean> sugarRushSlowsTime;
    public final Supplier<Double> magneticTabletLootChance;
    public final Supplier<Double> primordialTabletLootChance;
    public final Supplier<Double> toxicTabletLootChance;
    public final Supplier<Double> abyssalTabletLootChance;
    public final Supplier<Double> forlornTabletLootChance;
    public final Supplier<Double> candyTabletLootChance;
    public final Supplier<Double> cabinMapLootChance;
    public final Supplier<Boolean> cartographersSellCabinMaps;
    public final Supplier<Boolean> wanderingTradersSellCabinMaps;
    public final Supplier<Boolean> lootChestInWitchHuts;
    public final Supplier<Boolean> enchantmentsInLoot;

    public ACServerConfig(final IConfigBuilder builder) {
        builder.push("generation");
        caveBiomeMeanWidth = builder.defineDouble("cave_biome_mean_width", "Average radius (in blocks) of an Alex's Caves cave biome.", "cave_biome_mean_width", 300D, 10.0D, Double.MAX_VALUE);
        caveBiomeMeanSeparation = builder.defineInt("cave_biome_mean_separation", "Average separation (in blocks) between each Alex's Caves cave biome.", "cave_biome_mean_separation", 900, 50, Integer.MAX_VALUE);
        caveBiomeWidthRandomness = builder.defineDouble("cave_biome_width_randomness", "How irregularly shaped Alex's Caves cave biomes can generate. 0 = all biomes nearly circular. 1 = biomes completely squiggly in shape.", "cave_biome_width_randomness", 0.15D, 0, 1D);
        caveBiomeSpacingRandomness = builder.defineDouble("cave_biome_spacing_randomness", "Average spacing in between Alex's Caves cave biomes. 0 = all biomes nearly perfectly equidistant. 1 = biomes completely randomly spread out, sometimes next to eachother.", "cave_biome_spacing_randomness", 0.45D, 0, 1D);
        caveBiomeLocateRadius = builder.defineInt("cave_biome_locate_radius", "How far (in blocks) '/locate biome' searches when every biome it could match is an Alex's Caves biome. Vanilla's limit is 6400, which AC biomes routinely generate beyond. The search blocks the server thread, so the sample grid is coarsened along with the radius to keep the cost near vanilla's; the effective radius is therefore capped at 250 times half of cave_biome_mean_width.", "cave_biome_locate_radius", 32000, 6400, 1000000);
        warnGenerationIncompatibility = builder.defineBool("warn_generation_incompatibility", "Whether to warn users when a server starts if an incompatible generation mod is detected.", "warn_generation_incompatibility", true);
        builder.pop();
        builder.push("mob-spawning");
        caveCreatureSpawnCountModifier = builder.defineDouble("cave_creature_spawn_count_modifier", "Cave Creatures (All dinosaurs, raycats, etc) spawn at this frequency. Their cap is calculated by multiplying this number with the default mob cap for surface animals.", "cave_creature_spawn_count_modifier", 1.75D, 0, 10D);
        drownedDivingGearSpawnChance = builder.defineDouble("drowned_diving_gear_spawn_chance", "The percent chance that drowned have to spawn wearing diving gear in the Abyssal Chasm. 0 = no diving gear wearing drowned will spawn", "drowned_diving_gear_spawn_chance", 0.2D, 0, 1D);
        builder.pop();
        builder.push("mob-behavior");
        pathfindingThreads = builder.defineInt("pathfinding_threads", "How many cpu cores big mobs(tremorzilla, atlatitan, grottoceratops etc) should utilize when pathing. Bigger number = less impact on TPS", "pathfinding_threads", 5, 1, 100);
        luxtructosaurusBlockDropChance = builder.defineDouble("luxtructosaurus_block_drop_chance", "Chance that blocks destroyed by luxtructosaurus attacks drop themselves, if mob griefing is enabled.", "luxtructosaurus_block_drop_chance", 0.75D, 0, 1D);
        atlatitanMaxExplosionResistance = builder.defineInt("atlatitan_max_block_explosion_resistance", "The maximum explosion resistance that a block can have to be destroyed by an atlatitan stomp. Set to zero to disable all atlatitan block breaking.", "atlatitan_max_block_explosion_resistance", 10, 0, Integer.MAX_VALUE);
        nucleeperFuseTime = builder.defineInt("nucleeper_fuse_time", "How long (in game ticks) it takes for a nucleeper to explode.", "nucleeper_fuse_time", 300, 20, Integer.MAX_VALUE);
        devastatingTremorzillaBeam = builder.defineBool("devastating_tremorzilla_beam", "True if the Tremorzilla beam breaks even more blocks.", "devastating_tremorzilla_beam", true);
        watcherPossession = builder.defineBool("watcher_possession", "Whether the Watcher can take control of the camera.", "watcher_possession", true);
        watcherPossessionCooldown = builder.defineInt("watcher_possession_cooldown", "How long (in game ticks) between watcher possession attempts.", "watcher_possession_cooldown", 300, 20, 24000);
        builder.pop();
        builder.push("block-behavior");
        walkingOnMagnets = builder.defineBool("walking_on_magnets", "True if players wearing boots can walk on any scarlet neodymium surface.", "walking_on_magnets", true);
        amberMonolithMeanTime = builder.defineInt("amber_monolith_mean_time", "How long (in game ticks) it usually takes for an amber monolith to spawn an animal.", "amber_monolith_mean_time", 32000, 1000, Integer.MAX_VALUE);
        nuclearFurnaceBlastingOnly = builder.defineBool("nuclear_furnace_blasting_only", "True if the Nuclear Furnace only uses 'Blasting' recipes, false to use all smelting recipes.", "nuclear_furnace_blasting_only", true);
        nuclearFurnaceCustomType = builder.defineBool("nuclear_furnace_custom_type", "True if the Nuclear Furnace should only use recipes using the `alexscaves:nuclear_furnace` recipe type, false to use regular behavior.", "nuclear_furnace_custom_type", false);
        builder.pop();
        builder.push("item-behavior");
        onlyOneResearchNeeded = builder.defineBool("only_one_research_needed", "True if one Cave Codex is all that is needed to unlock every Cave Compendium entry.", "only_one_research_needed", false);
        caveMapSearchAttempts = builder.defineInt("cave_map_search_attempts", "How many attempts to find a biome a cave map engages in when used. Increase this to increase the search radius, or decrease it to make them faster.", "cave_map_search_attempts", 128000, 64, Integer.MAX_VALUE);
        caveMapSearchWidth = builder.defineInt("cave_map_search_width", "How wide each search attempt scans for a biome. Increasing this generally makes cave biome maps faster - at the cost of losing fidelity(may skip biomes smaller than this in block width).", "cave_map_search_width", 64, 4, 256);
        nukeMaxBlockExplosionResistance = builder.defineInt("nuke_max_block_explosion_resistance", "The maximum explosion resistance that a block can have to be destroyed by a nuclear explosion. Set to zero to disable all nuclear explosion block breaking.", "nuke_max_block_explosion_resistance", 1000, 0, Integer.MAX_VALUE);
        nukesSpawnItemDrops = builder.defineBool("nuke_spawn_item_drops", "Whether some block items are dropped by nuclear explosions. False if all destroyed blocks do not drop items.", "nuke_spawn_item_drops", true);
        nukeExplosionSizeModifier = builder.defineDouble("nuclear_explosion_size_modifier", "The scale of nuclear bomb destruction. multiply this by 16 to get the radius of a nuclear bomb explosion.", "nuclear_explosion_size_modifier", 3.0D, 0.0, Double.MAX_VALUE);
        totemOfPossessionPlayers = builder.defineBool("totem_of_possession_works_on_players", "Whether the Totem of Possession can be applied to players.", "totem_of_possession_works_on_players", true);
        darknessCloakChargeTime = builder.defineInt("darkness_cloak_charge_time", "The amount of time (in ticks) it takes to charge up the Cloak of Darkness ability.", "darkness_cloak_charge_time", 1000, 20, Integer.MAX_VALUE);
        darknessCloakFlightTime = builder.defineInt("darkness_cloak_fly_time", "The amount of time (in ticks) that players can fly with the Cloak of Darkness ability.", "darkness_cloak_fly_time", 200, 20, Integer.MAX_VALUE);
        builder.pop();
        builder.push("potion-behavior");
        sugarRushSlowsTime = builder.defineBool("sugar_rush_slows_time", "Whether the Sugar Rush changes the tick rate of the game in the area of affected players.", "sugar_rush_slows_time", true);
        builder.pop();
        builder.push("vanilla-changes");
        magneticTabletLootChance = builder.defineDouble("magnetic_tablet_loot_chance", "percent chance of bastion having a cave tablet for magnetic caves in its loot table:", "magnetic_tablet_loot_chance", 0.45D, 0.0, 1.0D);
        primordialTabletLootChance = builder.defineDouble("primordial_tablet_loot_chance", "percent chance of suspicious sand having a cave tablet for primordial caves in its loot table:", "primordial_tablet_loot_chance", 0.15D, 0.0, 1.0D);
        toxicTabletLootChance = builder.defineDouble("toxic_tablet_loot_chance", "percent chance of jungle temple having a cave tablet for toxic caves in its loot table:", "toxic_tablet_loot_chance", 0.5D, 0.0, 1.0D);
        abyssalTabletLootChance = builder.defineDouble("abyssal_tablet_loot_chance", "percent chance of underwater ruins having a cave tablet for abyssal chasm in its loot table:", "abyssal_tablet_loot_chance", 0.4D, 0.0, 1.0D);
        forlornTabletLootChance = builder.defineDouble("forlorn_tablet_loot_chance", "percent chance of mansion having a cave tablet for forlorn hollows in its loot table:", "forlorn_tablet_loot_chance", 0.75D, 0.0, 1.0D);
        candyTabletLootChance = builder.defineDouble("candy_cavity_loot_chance", "percent chance of witch hut chest having a cave tablet for candy cavity in its loot table:", "candy_cavity_loot_chance", 0.9D, 0.0, 1.0D);
        cabinMapLootChance = builder.defineDouble("cabin_map_loot_chance", "percent chance of abandoned mineshaft chests having a map to a nearby underground mineshaft in their loot table:", "cabin_map_loot_chance", 0.15D, 0.0, 1.0D);
        cartographersSellCabinMaps = builder.defineBool("cartographers_sell_cabin_maps", "Whether the Cartographer Villagers can sell maps to Underground Cabins.", "cartographers_sell_cabin_maps", true);
        wanderingTradersSellCabinMaps = builder.defineBool("wandering_traders_sell_cabin_maps", "Whether the Wandering Traders can sell maps to Underground Cabins.", "wandering_traders_sell_cabin_maps", true);
        lootChestInWitchHuts = builder.defineBool("loot_chest_in_witch_huts", "Whether a loot chest is added to vanilla's witch huts. This is included to provide another place to find candy cavity biome cave tablets.", "loot_chest_in_witch_huts", true);
        enchantmentsInLoot = builder.defineBool("enchantments_in_loot", "Whether the Enchantments added by AC appear in vanilla loot tables.", "enchantments_in_loot", false);
        builder.pop();
    }
}
