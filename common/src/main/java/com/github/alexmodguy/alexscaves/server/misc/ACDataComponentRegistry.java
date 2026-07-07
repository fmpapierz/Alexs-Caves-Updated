package com.github.alexmodguy.alexscaves.server.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Supplier;

/**
 * Data components, registered through the loader-agnostic {@link RegistrationProvider} against the vanilla
 * {@code DATA_COMPONENT_TYPE} registry (the NeoForge {@code DeferredRegister.DataComponents} was loader-specific).
 */
public class ACDataComponentRegistry {

    public static final RegistrationProvider<DataComponentType<?>> DEF_REG =
            Registration.create(Registries.DATA_COMPONENT_TYPE, AlexsCaves.MODID);

    public static final Supplier<DataComponentType<ResourceKey<Biome>>> CAVE_BIOME = DEF_REG.register("cave_biome", () ->
            DataComponentType.<ResourceKey<Biome>>builder()
                    .persistent(ResourceKey.codec(Registries.BIOME))
                    .networkSynchronized(ResourceKey.streamCodec(Registries.BIOME))
                    .build());

    /** Forces class-init so the entries above register. NeoForge flushes DEF_REG via NeoForgeRegistration. */
    public static void init() {
    }
}
