package com.github.alexmodguy.alexscaves.client.event;

/**
 * A splash text override produced by {@link ACClientEventHandlers#splashTextPre}. Non-null means the
 * splash should be replaced; null means AC has no opinion.
 */
public record ACSplashOverride(String text, int color) {
}
