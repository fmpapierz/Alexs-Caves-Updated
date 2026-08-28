package com.github.alexmodguy.alexscaves.platform.services;

import java.util.function.Supplier;

/**
 * Loader-agnostic config builder. The config classes ({@code ACServerConfig}, {@code ACClientConfig}) declare
 * their values against this interface and expose them as {@link Supplier}s, so read sites
 * ({@code AlexsCaves.COMMON_CONFIG.someValue.get()}) are identical on every loader.
 *
 * <p>On NeoForge this wraps a {@code ModConfigSpec.Builder} (whose {@code ConfigValue}s already implement
 * {@link Supplier}); on Fabric a file-backed TOML builder writes and reads the same
 * {@code config/alexscaves-*.toml} files.
 */
public interface IConfigBuilder {

    /** Begin a config section/category. Both loaders map this to a TOML table. */
    void push(String section);

    /** End the current section. */
    void pop();

    Supplier<Double> defineDouble(String key, String comment, String translation, double defaultValue, double min, double max);

    Supplier<Integer> defineInt(String key, String comment, String translation, int defaultValue, int min, int max);

    Supplier<Boolean> defineBool(String key, String comment, String translation, boolean defaultValue);
}
