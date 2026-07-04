package com.github.alexmodguy.alexscaves.fabric.registration;

import com.github.alexmodguy.alexscaves.platform.services.IRegistrationFactory;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Fabric implementation of {@link IRegistrationFactory}. There is no deferred registration on
 * Fabric, so objects are created and registered into the vanilla {@link Registry} immediately when
 * {@link RegistrationProvider#register} is called.
 */
public class FabricRegistrationFactory implements IRegistrationFactory {

    @Override
    @SuppressWarnings("unchecked")
    public <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        if (registry == null) {
            throw new IllegalStateException("No registry found for key " + registryKey.identifier()
                    + " (Fabric registration of " + modid + ")");
        }
        return new FabricRegistrationProvider<>(registry, registryKey, modid);
    }

    private static final class FabricRegistrationProvider<T> implements RegistrationProvider<T> {

        private final Registry<T> registry;
        private final ResourceKey<? extends Registry<T>> registryKey;
        private final String modid;
        private final List<RegistryObject<T, ? extends T>> entries = new ArrayList<>();

        private FabricRegistrationProvider(Registry<T> registry,
                                           ResourceKey<? extends Registry<T>> registryKey,
                                           String modid) {
            this.registry = registry;
            this.registryKey = registryKey;
            this.modid = modid;
        }

        @Override
        public <R extends T> RegistryObject<T, R> register(String name, Supplier<R> supplier) {
            Identifier id = Identifier.fromNamespaceAndPath(modid, name);
            ResourceKey<T> key = ResourceKey.create(registryKey, id);
            R value = supplier.get();
            Registry.register(registry, key, value);
            Holder<T> holder = registry.wrapAsHolder(value);
            FabricRegistryObject<T, R> object = new FabricRegistryObject<>(value, holder, key, id);
            entries.add(object);
            return object;
        }

        @Override
        public Collection<RegistryObject<T, ? extends T>> getEntries() {
            return List.copyOf(entries);
        }

        @Override
        public ResourceKey<? extends Registry<T>> getRegistryKey() {
            return registryKey;
        }
    }

    private record FabricRegistryObject<T, R extends T>(R value, Holder<T> holder, ResourceKey<T> key,
                                                        Identifier id) implements RegistryObject<T, R> {

        @Override
        public R get() {
            return value;
        }

        @Override
        public Holder<T> asHolder() {
            return holder;
        }

        @Override
        public ResourceKey<T> getKey() {
            return key;
        }

        @Override
        public Identifier getId() {
            return id;
        }
    }
}
