package com.github.alexmodguy.alexscaves.fabric.registration;

import com.github.alexmodguy.alexscaves.platform.services.IRegistrationFactory;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Fabric implementation of {@link IRegistrationFactory}, using DEFERRED registration.
 *
 * <p>NeoForge defers registration to its {@code RegisterEvent}, so a {@code register(name, () -> new BlockItem(
 * BLOCK.get(), ...))} supplier only runs after every registry class is fully loaded. Fabric has no such event, and
 * registering eagerly (calling the supplier inside a registry class's static initializer) breaks the moment one
 * registry's supplier references another registry's not-yet-initialised entry (e.g. ACItemRegistry static-init
 * calling ACBlockRegistry.PEWEN_DOOR.get() before ACBlockRegistry finished). So we mirror NeoForge: {@code register}
 * only records the (key, supplier); the suppliers run in {@link #flushAll()}, invoked once from the mod initializer
 * after all registry classes have been class-loaded, in the order the providers were created (blocks first, etc.).
 */
public class FabricRegistrationFactory implements IRegistrationFactory {

    /** Every provider created, in creation order — which (because the initializer touches registry classes in
     * dependency order) is also flush order: blocks before block-entities/items, etc. */
    private static final List<FabricRegistrationProvider<?>> ALL_PROVIDERS = new ArrayList<>();

    /**
     * Run every recorded registration. Call once, after all AC registry classes have been class-loaded.
     *
     * <p>Flush in vanilla's canonical REGISTRY order (blocks/entities before items, effects before potions, ...)
     * rather than provider-creation order, so cross-registry supplier references resolve at flush time
     * (BlockItem -&gt; block, SpawnEgg -&gt; entity type, potion -&gt; effect). {@code BuiltInRegistries.REGISTRY} iterates
     * registries in vanilla's own registration/dependency order — exactly what NeoForge's per-registry RegisterEvent
     * relies on. Datapack registries (absent from BuiltInRegistries) sort last; they are no-ops here anyway.
     */
    public static void flushAll() {
        java.util.Map<net.minecraft.resources.Identifier, Integer> order = new java.util.HashMap<>();
        int idx = 0;
        for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
            order.put(registry.key().identifier(), idx++);
        }
        ALL_PROVIDERS.sort(java.util.Comparator.comparingInt(
                p -> order.getOrDefault(p.getRegistryKey().identifier(), Integer.MAX_VALUE)));
        for (FabricRegistrationProvider<?> provider : ALL_PROVIDERS) {
            provider.flush();
        }
    }

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("alexscaves");

    @Override
    @SuppressWarnings("unchecked")
    public <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        // Datapack (dynamic) registries such as minecraft:frog_variant are not in BuiltInRegistries; they are loaded
        // from JSON via RegistryDataLoader. We can't code-register into them on Fabric, so those entries are created
        // but not registered (TODO(fabric): supply them as built-in JSON datapack entries). Built-in registries work.
        Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        if (registry == null) {
            LOGGER.warn("Alex's Caves (Fabric): '{}' is not a built-in registry (likely a datapack registry); its "
                    + "entries will be constructed but not registered on Fabric yet.", registryKey.identifier());
        }
        FabricRegistrationProvider<T> provider = new FabricRegistrationProvider<>(registry, registryKey, modid);
        ALL_PROVIDERS.add(provider);
        return provider;
    }

    private static final class FabricRegistrationProvider<T> implements RegistrationProvider<T> {

        private final Registry<T> registry;
        private final ResourceKey<? extends Registry<T>> registryKey;
        private final String modid;
        private final List<RegistryObject<T, ? extends T>> entries = new ArrayList<>();
        private final List<Runnable> pending = new ArrayList<>();
        private HolderGetter<T> registrationLookup;
        /** 0 = not probed, 1 = forward holders supported (non-intrusive), 2 = flush-time holders only. */
        private int holderMode = 0;
        private boolean flushed = false;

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
            FabricRegistryObject<T, R> object = new FabricRegistryObject<>(key, id);
            // Try to capture the registry's canonical Holder.Reference NOW (unbound), so asHolder() never returns null
            // even when called at static-init (e.g. ACEffectRegistry.RAGE = register(...).asHolder(), captured by
            // ACFoods long before the flush) — the registration HolderGetter puts a pending reference into the
            // registry's byKey, and Registry.register at flush reuses+binds that very reference. Intrusive registries
            // (blocks/items) can't create holders without a value; for those we fall back to a flush-time holder
            // (safe here because AC references those via get(), not a static-init asHolder()).
            object.setHolder(createForwardHolder(key));
            entries.add(object);
            pending.add(() -> {
                R value = supplier.get();
                if (registry != null) {
                    Registry.register(registry, key, value); // binds the pending reference if there was one
                    if (object.asHolder() == null) {
                        object.setHolder(registry.wrapAsHolder(value)); // intrusive registry: holder from the value
                    }
                }
                object.setValue(value);
            });
            return object;
        }

        private Holder<T> createForwardHolder(ResourceKey<T> key) {
            if (holderMode == 2 || !(registry instanceof net.minecraft.core.MappedRegistry<T> mappedRegistry)) {
                return null;
            }
            if (registrationLookup == null) {
                registrationLookup = mappedRegistry.createRegistrationLookup();
            }
            if (holderMode == 1) {
                return registrationLookup.getOrThrow(key);
            }
            // holderMode == 0: probe once. Intrusive registries throw "can't create new holders without value".
            try {
                Holder<T> holder = registrationLookup.getOrThrow(key);
                holderMode = 1;
                return holder;
            } catch (IllegalStateException intrusiveRegistry) {
                holderMode = 2;
                return null;
            }
        }

        private void flush() {
            if (flushed) {
                return;
            }
            flushed = true;
            for (Runnable registration : pending) {
                registration.run();
            }
            pending.clear();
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

    /** Handle over a registry entry. The {@link #asHolder() holder} is the registry's canonical reference — a forward
     * reference captured (and later bound) for non-intrusive registries, or the value's holder for intrusive ones
     * (blocks/items), filled in at {@link #flush}. {@link #get() value} is filled in at flush. */
    private static final class FabricRegistryObject<T, R extends T> implements RegistryObject<T, R> {

        private final ResourceKey<T> key;
        private final Identifier id;
        private Holder<T> holder;
        private R value;

        private FabricRegistryObject(ResourceKey<T> key, Identifier id) {
            this.key = key;
            this.id = id;
        }

        private void setValue(R value) {
            this.value = value;
        }

        private void setHolder(Holder<T> holder) {
            this.holder = holder;
        }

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
