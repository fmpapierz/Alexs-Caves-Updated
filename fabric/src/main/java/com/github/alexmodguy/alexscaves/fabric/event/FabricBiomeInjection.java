package com.github.alexmodguy.alexscaves.fabric.event;

import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSourceAccessor;
import com.github.alexmodguy.alexscaves.server.level.biome.MultiNoiseBiomeSourceAccessor;
import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Fabric equivalent of NeoForge's {@code CommonEvents#onServerAboutToStart} biome-source expansion. fabric-biome-api-v1
 * ({@code BiomeModifications}) can only modify existing biomes, it cannot add new biomes to the overworld noise source,
 * so AC's native approach is ported: the overworld {@link net.minecraft.world.level.biome.MultiNoiseBiomeSource} is
 * given a resource-key -> holder lookup and its {@code possibleBiomes} set is expanded with AC's cave biomes (via the
 * {@link BiomeSourceAccessor} mixin), after which {@code MultiNoiseBiomeSourceMixin} / {@code ChunkStatusMixin} place
 * them by rarity during chunk generation.
 *
 * <p>Hooked to {@link ServerLifecycleEvents#SERVER_STARTING}, which fires after registries are frozen and before the
 * overworld / spawn chunks are generated — the same window as NeoForge's {@code ServerAboutToStartEvent}.
 */
public final class FabricBiomeInjection {

    private static final Logger LOGGER = LoggerFactory.getLogger("alexscaves");

    private FabricBiomeInjection() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            ACBiomeRarity.init();
            RegistryAccess registryAccess = server.registryAccess();
            Registry<Biome> allBiomes = registryAccess.lookupOrThrow(Registries.BIOME);
            Registry<LevelStem> levelStems = registryAccess.lookupOrThrow(Registries.LEVEL_STEM);
            Map<ResourceKey<Biome>, Holder<Biome>> biomeMap = new HashMap<>();
            for (ResourceKey<Biome> biomeResourceKey : allBiomes.registryKeySet()) {
                Optional<Holder.Reference<Biome>> holderOptional = allBiomes.get(biomeResourceKey);
                holderOptional.ifPresent(biomeHolder -> biomeMap.put(biomeResourceKey, biomeHolder));
            }
            for (ResourceKey<LevelStem> levelStemResourceKey : levelStems.registryKeySet()) {
                Optional<Holder.Reference<LevelStem>> holderOptional = levelStems.get(levelStemResourceKey);
                if (holderOptional.isEmpty()) {
                    continue;
                }
                if (holderOptional.get().value().generator().getBiomeSource() instanceof BiomeSourceAccessor expandedBiomeSource) {
                    expandedBiomeSource.setResourceKeyMap(biomeMap);
                    // Seed the rarity sampler up front. ChunkStatusMixin only refreshes this while chunks are being
                    // generated, so anything that queries the biome source without generating -- /locate biome, the
                    // cave biome map -- would otherwise sample a seed-0 Voronoi layout with a null dimension.
                    if (expandedBiomeSource instanceof MultiNoiseBiomeSourceAccessor sampledBiomeSource) {
                        sampledBiomeSource.setLastSampledSeed(server.getWorldGenSettings().options().seed());
                        sampledBiomeSource.setLastSampledDimension(Registries.levelStemToLevel(levelStemResourceKey));
                    }
                    if (levelStemResourceKey.equals(LevelStem.OVERWORLD)) {
                        ImmutableSet.Builder<Holder<Biome>> biomeHolders = ImmutableSet.builder();
                        int injected = 0;
                        for (ResourceKey<Biome> biomeResourceKey : ACBiomeRegistry.ALEXS_CAVES_BIOMES) {
                            Optional<Holder.Reference<Biome>> holder = allBiomes.get(biomeResourceKey);
                            if (holder.isPresent()) {
                                biomeHolders.add(holder.get());
                                injected++;
                            }
                        }
                        expandedBiomeSource.expandBiomesWith(biomeHolders.build());
                        LOGGER.info("Alex's Caves (Fabric): injected {} cave biome(s) into the overworld biome source.", injected);
                    }
                }
                refreshFeaturesPerStep(holderOptional.get().value().generator());
            }
        });
    }

    /**
     * Rebuilds {@code ChunkGenerator#featuresPerStep} so the next read sees the expanded {@code possibleBiomes} set.
     *
     * <p>The client can force that memoized snapshot before the server thread exists - on world load, and again on
     * "Re-Create World" - and the same LevelStem objects are then handed to the server. A snapshot taken before AC
     * expands the biome source makes AC's placed features resolve to index -1 in FeatureSorter's index mapping, and
     * biome decoration throws IndexOutOfBoundsException. Plain fresh-create is the only path that never forces it
     * early, which is why creating a world appeared to work while reloading it crashed.
     *
     * <p>NeoForge patches this platform-side (its field is a Lazy with a public refreshFeaturesPerStep()); Fabric has
     * no such patch, so we rebuild the supplier the way fabric-biome-api-v1 does. Lazy and idempotent: nothing is
     * evaluated here, and rebuilding with nothing expanded yields an identical list.
     */
    @SuppressWarnings("deprecation") // getBiomeGenerationSettings is deprecated but is exactly the
                                     // generationSettingsGetter the vanilla constructor lambda captures
    private static void refreshFeaturesPerStep(ChunkGenerator generator) {
        generator.featuresPerStep = Suppliers.memoize(
                () -> FeatureSorter.buildFeaturesPerStep(
                        List.copyOf(generator.getBiomeSource().possibleBiomes()),
                        biomeHolder -> generator.getBiomeGenerationSettings(biomeHolder).features(),
                        true));
    }
}
