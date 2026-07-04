package com.github.alexmodguy.alexscaves.neoforge.registration;

import com.github.alexmodguy.alexscaves.platform.services.IRegistrationFactory;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** NeoForge implementation of {@link IRegistrationFactory}, backed by {@code DeferredRegister}. */
public class NeoForgeRegistrationFactory implements IRegistrationFactory {

    @Override
    public <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        DeferredRegister<T> deferredRegister = DeferredRegister.create(registryKey, modid);
        NeoForgeRegistration.enqueue(deferredRegister);
        return new NeoForgeRegistrationProvider<>(deferredRegister, registryKey);
    }

    private static final class NeoForgeRegistrationProvider<T> implements RegistrationProvider<T> {

        private final DeferredRegister<T> deferredRegister;
        private final ResourceKey<? extends Registry<T>> registryKey;
        private final List<RegistryObject<T, ? extends T>> entries = new ArrayList<>();

        private NeoForgeRegistrationProvider(DeferredRegister<T> deferredRegister,
                                             ResourceKey<? extends Registry<T>> registryKey) {
            this.deferredRegister = deferredRegister;
            this.registryKey = registryKey;
        }

        @Override
        public <R extends T> RegistryObject<T, R> register(String name, Supplier<R> supplier) {
            DeferredHolder<T, R> holder = deferredRegister.register(name, supplier);
            NeoForgeRegistryObject<T, R> object = new NeoForgeRegistryObject<>(holder);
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

    private static final class NeoForgeRegistryObject<T, R extends T> implements RegistryObject<T, R> {

        private final DeferredHolder<T, R> holder;

        private NeoForgeRegistryObject(DeferredHolder<T, R> holder) {
            this.holder = holder;
        }

        @Override
        public R get() {
            return holder.get();
        }

        @Override
        public Holder<T> asHolder() {
            return holder;
        }

        @Override
        public ResourceKey<T> getKey() {
            return holder.getKey();
        }

        @Override
        public Identifier getId() {
            return holder.getId();
        }
    }
}
