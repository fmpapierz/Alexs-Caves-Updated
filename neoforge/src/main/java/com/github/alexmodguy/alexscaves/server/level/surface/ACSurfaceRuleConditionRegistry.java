package com.github.alexmodguy.alexscaves.server.level.surface;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public class ACSurfaceRuleConditionRegistry {

    public static final RegistrationProvider<MapCodec<? extends SurfaceRules.ConditionSource>> DEF_REG = Registration.create(Registries.MATERIAL_CONDITION, AlexsCaves.MODID);

    public static final RegistryObject<MapCodec<? extends SurfaceRules.ConditionSource>, MapCodec<SimplexConditionSource>> AC_SIMPLEX_CONDITION = DEF_REG.register("ac_simplex", () -> SimplexConditionSource.CODEC);

    public static final RegistryObject<MapCodec<? extends SurfaceRules.ConditionSource>, MapCodec<BiomeKeyConditionSource>> AC_BIOME_CONDITION = DEF_REG.register("ac_biome", () -> BiomeKeyConditionSource.CODEC);

    public static SurfaceRules.ConditionSource simplexCondition(float noiseMin, float noiseMax, float noiseScale, float yScale, int offsetType) {
        return new SimplexConditionSource(noiseMin, noiseMax, noiseScale, yScale, offsetType);
    }

    public static SurfaceRules.ConditionSource isBiome(ResourceKey<Biome>... biomes) {
        return new BiomeKeyConditionSource(List.of(biomes));
    }

    private static final Field CONTEXT_BLOCK_X = makeAccessible(ObfuscationReflectionHelper.findField(SurfaceRules.Context.class, "blockX"));
    private static final Field CONTEXT_BLOCK_Y = makeAccessible(ObfuscationReflectionHelper.findField(SurfaceRules.Context.class, "blockY"));
    private static final Field CONTEXT_BLOCK_Z = makeAccessible(ObfuscationReflectionHelper.findField(SurfaceRules.Context.class, "blockZ"));
    private static final Method CONTEXT_GET_BIOME = makeAccessible(ObfuscationReflectionHelper.findMethod(SurfaceRules.Context.class, "getBiome"));

    private static Field makeAccessible(Field field) {
        field.setAccessible(true);
        return field;
    }

    private static Method makeAccessible(Method method) {
        method.setAccessible(true);
        return method;
    }

    @SuppressWarnings("unchecked")
    private static Holder<Biome> contextBiome(SurfaceRules.Context context) {
        try {
            return (Holder<Biome>) CONTEXT_GET_BIOME.invoke(context);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static int contextCoord(Field field, SurfaceRules.Context context) {
        try {
            return field.getInt(context);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private record SimplexConditionSource(float noiseMin, float noiseMax, float noiseScale, float yScale,
                                          int offsetType) implements SurfaceRules.ConditionSource {
        private static final MapCodec<SimplexConditionSource> CODEC = RecordCodecBuilder.mapCodec((group) -> {
            return group.group(Codec.floatRange(-1F, 1F).fieldOf("noise_min").forGetter(SimplexConditionSource::noiseMin), Codec.floatRange(-1F, 1F).fieldOf("noise_max").forGetter(SimplexConditionSource::noiseMax), Codec.floatRange(1F, 10000F).fieldOf("noise_scale").forGetter(SimplexConditionSource::noiseScale), Codec.floatRange(0F, 10000F).fieldOf("y_scale").forGetter(SimplexConditionSource::yScale), Codec.intRange(0, 128).fieldOf("offset_type").forGetter(SimplexConditionSource::offsetType)).apply(group, SimplexConditionSource::new);
        });

        @Override
        public MapCodec<? extends SurfaceRules.ConditionSource> codec() {
            return CODEC;
        }

        public SurfaceRules.Condition apply(final SurfaceRules.Context contextIn) {
            class NoiseCondition implements SurfaceRules.Condition {

                private SurfaceRules.Context context;

                NoiseCondition(SurfaceRules.Context context) {
                    this.context = context;
                }

                public boolean test() {
                    int blockX = contextCoord(CONTEXT_BLOCK_X, context);
                    int blockY = contextCoord(CONTEXT_BLOCK_Y, context);
                    int blockZ = contextCoord(CONTEXT_BLOCK_Z, context);
                    double f = ACMath.sampleNoise3D(blockX + (offsetType * 1000), (int) ((blockY * yScale + offsetType * 2000)), blockZ - (offsetType * 3000), SimplexConditionSource.this.noiseScale);
                    return f > SimplexConditionSource.this.noiseMin && f <= SimplexConditionSource.this.noiseMax;
                }
            }
            return new NoiseCondition(contextIn);
        }
    }

    private record BiomeKeyConditionSource(List<ResourceKey<Biome>> biomes) implements SurfaceRules.ConditionSource {
        private static final MapCodec<BiomeKeyConditionSource> CODEC = RecordCodecBuilder.mapCodec((group) -> {
            return group.group(Identifier.CODEC.xmap(id -> ResourceKey.create(Registries.BIOME, id), ResourceKey::identifier).listOf().fieldOf("biome_is").forGetter(BiomeKeyConditionSource::biomes)).apply(group, BiomeKeyConditionSource::new);
        });

        @Override
        public MapCodec<? extends SurfaceRules.ConditionSource> codec() {
            return CODEC;
        }

        public SurfaceRules.Condition apply(final SurfaceRules.Context contextIn) {
            class BiomeCondition implements SurfaceRules.Condition {

                private final SurfaceRules.Context context;

                BiomeCondition(SurfaceRules.Context context) {
                    this.context = context;
                }

                public boolean test() {
                    Holder<Biome> current = contextBiome(context);
                    if (current == null) {
                        return false;
                    }
                    for (ResourceKey<Biome> key : BiomeKeyConditionSource.this.biomes) {
                        if (current.is(key)) {
                            return true;
                        }
                    }
                    return false;
                }
            }
            return new BiomeCondition(contextIn);
        }
    }
}
