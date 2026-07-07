package com.github.alexmodguy.alexscaves.neoforge.config;

import com.github.alexmodguy.alexscaves.platform.services.IConfigBuilder;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.function.Supplier;

/**
 * NeoForge {@link IConfigBuilder} that wraps a {@link ModConfigSpec.Builder}. Its {@code ConfigValue}s already
 * implement {@link Supplier}, so they are returned directly. Call {@link ModConfigSpec.Builder#build()} on the
 * wrapped builder after the config object is constructed to obtain the spec for {@code registerConfig}.
 */
public class NeoForgeConfigBuilder implements IConfigBuilder {

    private final ModConfigSpec.Builder builder;

    public NeoForgeConfigBuilder(ModConfigSpec.Builder builder) {
        this.builder = builder;
    }

    @Override
    public void push(String section) {
        builder.push(section);
    }

    @Override
    public void pop() {
        builder.pop();
    }

    @Override
    public Supplier<Double> defineDouble(String key, String comment, String translation, double defaultValue, double min, double max) {
        return builder.comment(comment).translation(translation).defineInRange(key, defaultValue, min, max);
    }

    @Override
    public Supplier<Integer> defineInt(String key, String comment, String translation, int defaultValue, int min, int max) {
        return builder.comment(comment).translation(translation).defineInRange(key, defaultValue, min, max);
    }

    @Override
    public Supplier<Boolean> defineBool(String key, String comment, String translation, boolean defaultValue) {
        return builder.comment(comment).translation(translation).define(key, defaultValue);
    }
}
