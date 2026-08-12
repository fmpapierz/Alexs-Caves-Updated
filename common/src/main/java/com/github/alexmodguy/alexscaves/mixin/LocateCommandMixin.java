package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.util.Pair;
import net.minecraft.commands.arguments.ResourceOrTagArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

/**
 * Widens {@code /locate biome} for Alex's Caves cave biomes only.
 *
 * <p>Vanilla searches 6400 blocks on a 32-block grid, both literals inlined at the call site in
 * {@code LocateCommand#locateBiome}. AC biomes are not placed by the multi-noise climate parameters - they are
 * stamped in by the Voronoi rarity system at roughly 1200 blocks mean separation and then filtered by per-biome
 * continentalness and depth conditions, so the nearest instance of one specific cave biome is regularly beyond
 * 6400 and the command reports "not found" for a biome that generates perfectly well.
 *
 * <p>Vanilla's parameters are tried first and returned untouched when they succeed, so nothing that works today
 * changes its answer or its position; only on a miss is the search repeated wider.
 *
 * <p>Cost is {@code (radius/step)^2} columns. The step is derived from the radius so the widened pass always walks
 * a fixed number of columns rather than exploding with the radius, and the radius is then capped at what that step
 * can reach. Both directions matter: cave biomes are only a few hundred blocks across, so the step may never exceed
 * half of {@code cave_biome_mean_width} or the search can stride straight over one.
 */
@Mixin(LocateCommand.class)
public class LocateCommandMixin {

    /** Spiral rings walked in the widened pass, fixing the column count regardless of the configured radius. */
    @Unique
    private static final int ALEXSCAVES$SAMPLE_RINGS = 250;

    @WrapOperation(
            method = "locateBiome(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/arguments/ResourceOrTagArgument$Result;)I",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;findClosestBiome3d(Ljava/util/function/Predicate;Lnet/minecraft/core/BlockPos;III)Lcom/mojang/datafixers/util/Pair;"),
            require = 1
    )
    private static Pair<BlockPos, Holder<Biome>> alexscaves$widenCaveBiomeSearch(
            ServerLevel level,
            Predicate<Holder<Biome>> biomeTest,
            BlockPos origin,
            int searchRadius,
            int horizontalStep,
            int verticalStep,
            Operation<Pair<BlockPos, Holder<Biome>>> original) {

        Pair<BlockPos, Holder<Biome>> vanilla =
                original.call(level, biomeTest, origin, searchRadius, horizontalStep, verticalStep);
        if (vanilla != null || !alexscaves$onlyMatchesCaveBiomes(biomeTest)) {
            return vanilla;
        }

        int requested = Math.max(searchRadius, AlexsCaves.COMMON_CONFIG.caveBiomeLocateRadius.get());
        // Never finer than vanilla (pure cost), never coarser than half a cave biome (could step over one).
        int maxStep = Math.max(horizontalStep, (int) (AlexsCaves.COMMON_CONFIG.caveBiomeMeanWidth.get() * 0.5D));
        int step = Math.max(horizontalStep, Math.min(requested / ALEXSCAVES$SAMPLE_RINGS, maxStep));
        int radius = Math.max(searchRadius, Math.min(requested, step * ALEXSCAVES$SAMPLE_RINGS));

        AlexsCaves.LOGGER.info(
                "/locate biome: no Alex's Caves biome within {} blocks, retrying to {} on a {}-block grid ({} sample columns)",
                searchRadius, radius, step, (2L * (radius / step) + 1L) * (2L * (radius / step) + 1L));
        return original.call(level, biomeTest, origin, radius, step, verticalStep);
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static boolean alexscaves$onlyMatchesCaveBiomes(Predicate<Holder<Biome>> biomeTest) {
        if (!(biomeTest instanceof ResourceOrTagArgument.Result)) {
            return false;
        }
        ResourceOrTagArgument.Result<Biome> result = (ResourceOrTagArgument.Result<Biome>) biomeTest;
        return result.unwrap().map(
                LocateCommandMixin::alexscaves$isCaveBiome,
                tag -> tag.size() > 0 && tag.stream().allMatch(LocateCommandMixin::alexscaves$isCaveBiome));
    }

    /** Membership in the rarity table, not the namespace: a biome switched off in config is never worth widening for. */
    @Unique
    private static boolean alexscaves$isCaveBiome(Holder<Biome> holder) {
        return holder.unwrapKey()
                .map(key -> BiomeGenerationConfig.BIOMES.containsKey(key)
                        && !BiomeGenerationConfig.isBiomeDisabledCompletely(key))
                .orElse(false);
    }
}
