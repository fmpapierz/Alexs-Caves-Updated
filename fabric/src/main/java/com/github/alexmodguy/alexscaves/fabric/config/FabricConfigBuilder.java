package com.github.alexmodguy.alexscaves.fabric.config;

import com.github.alexmodguy.alexscaves.platform.services.IConfigBuilder;

import java.util.function.Supplier;

/**
 * Fabric {@link IConfigBuilder}. There is no TOML config UI on the Fabric side yet, so every value simply
 * resolves to its declared default. (A file-backed implementation can replace this later without touching the
 * config classes or their read sites.)
 */
public class FabricConfigBuilder implements IConfigBuilder {

    @Override
    public void push(String section) {
    }

    @Override
    public void pop() {
    }

    @Override
    public Supplier<Double> defineDouble(String key, String comment, String translation, double defaultValue, double min, double max) {
        return () -> defaultValue;
    }

    @Override
    public Supplier<Integer> defineInt(String key, String comment, String translation, int defaultValue, int min, int max) {
        return () -> defaultValue;
    }

    @Override
    public Supplier<Boolean> defineBool(String key, String comment, String translation, boolean defaultValue) {
        return () -> defaultValue;
    }
}
