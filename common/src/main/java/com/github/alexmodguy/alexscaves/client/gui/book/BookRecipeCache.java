package com.github.alexmodguy.alexscaves.client.gui.book;

import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The client's copy of the book recipes a dedicated server resolved for it. Each recipe is asked for once and kept
 * for as long as the connection lasts — datapacks cannot change under a running connection, so a resolved display
 * stays correct — and the whole cache is dropped when the client connects somewhere else.
 */
public final class BookRecipeCache {

    private static final Map<Identifier, BookRecipeDisplay> RESOLVED = new HashMap<>();
    private static final Set<Identifier> REQUESTED = new HashSet<>();
    private static Object connection;

    private BookRecipeCache() {
    }

    /**
     * Ties the cache to one connection. Pass the client's current {@code ClientPacketListener} (as an opaque
     * identity); a different one means a different server, and everything cached is discarded.
     */
    public static void beginSession(@Nullable Object currentConnection) {
        if (connection != currentConnection) {
            connection = currentConnection;
            RESOLVED.clear();
            REQUESTED.clear();
        }
    }

    @Nullable
    public static BookRecipeDisplay get(Identifier recipeId) {
        return RESOLVED.get(recipeId);
    }

    /** True the first time a recipe is asked for on this connection, so it is requested exactly once. */
    public static boolean markRequested(Identifier recipeId) {
        return REQUESTED.add(recipeId);
    }

    public static void accept(Identifier recipeId, BookRecipeDisplay display) {
        RESOLVED.put(recipeId, display);
    }
}
