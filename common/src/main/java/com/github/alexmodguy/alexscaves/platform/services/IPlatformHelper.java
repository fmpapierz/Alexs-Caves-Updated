package com.github.alexmodguy.alexscaves.platform.services;

/**
 * Loader-agnostic queries about the running platform.
 *
 * <p>This is the canonical first platform service of the Alex's Caves multiloader split
 * (Phase F). Each mod loader provides an implementation, discovered at runtime through
 * {@link java.util.ServiceLoader} via {@link com.github.alexmodguy.alexscaves.platform.Services}.
 * As loader-coupled subsystems (registration, event bus, networking, fluids, …) are moved out of
 * {@code :neoforge} into {@code :common}, they gain sibling service interfaces alongside this one.
 */
public interface IPlatformHelper {

    /** Human-readable loader name, e.g. {@code "NeoForge"} or {@code "Fabric"}. */
    String getPlatformName();

    /** Whether a mod with the given id is loaded. */
    boolean isModLoaded(String modId);

    /** Whether we are in a development (deobfuscated) environment. */
    boolean isDevelopmentEnvironment();

    /**
     * The currently-running integrated/dedicated {@link net.minecraft.server.MinecraftServer}, or {@code null}
     * if none is running. Used by the vendored Citadel pathfinding thread for a work-queue/classloader fix;
     * callers must handle {@code null}.
     */
    net.minecraft.server.MinecraftServer getCurrentServer();

    /** Convenience label derived from {@link #isDevelopmentEnvironment()}. */
    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }
}
