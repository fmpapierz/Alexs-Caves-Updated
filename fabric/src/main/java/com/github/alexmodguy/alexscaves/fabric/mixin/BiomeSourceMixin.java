package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSourceAccessor;
import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Fabric copy of the NeoForge {@code BiomeSourceMixin}. Both loaders run mojmap 26.2, so this is the same target
 * ({@link BiomeSource}) and the same shadowed field. It makes every biome source implement
 * {@link BiomeSourceAccessor} so AC can (a) hold a resource-key -> holder lookup and (b) splice the mod's extra
 * worldgen biomes into the immutable {@code possibleBiomes} set. fabric-biome-api-v1 only modifies existing biomes,
 * it cannot add biomes to the noise source, so this native hook is ported verbatim.
 */
@Mixin(BiomeSource.class)
public class BiomeSourceMixin implements BiomeSourceAccessor {

    // 26.2: BiomeSource#possibleBiomes is private final; @Mutable lets us reassign it in
    // expandBiomesWith to inject the mod's extra worldgen biomes.
    @Mutable
    @Shadow
    private Supplier<Set<Holder<Biome>>> possibleBiomes;
    private boolean expanded;
    private Map<ResourceKey<Biome>, Holder<Biome>> map = new HashMap<>();

    @Override
    public void setResourceKeyMap(Map<ResourceKey<Biome>, Holder<Biome>> map) {
        this.map = map;
    }

    @Override
    public Map<ResourceKey<Biome>, Holder<Biome>> getResourceKeyMap() {
        return map;
    }

    @Override
    public void expandBiomesWith(Set<Holder<Biome>> newGenBiomes) {
        if(!expanded){
            ImmutableSet.Builder<Holder<Biome>> builder = ImmutableSet.builder();
            builder.addAll(this.possibleBiomes.get());
            builder.addAll(newGenBiomes);
            possibleBiomes = Suppliers.memoize(builder::build);
            expanded = true;
        }
    }

}
