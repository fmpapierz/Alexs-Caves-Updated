package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.AlexsCaves;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TEMPORARY render diagnostics. Render code runs every frame, so a plain log line floods the file and tells
 * you nothing; this logs the first few occurrences of each key and then every 200th, which is enough to answer
 * "does this code path run at all, and with what values" without drowning the log.
 *
 * <p>Delete this class and its call sites once the cave book and the potion-effect layer are settled.</p>
 */
public final class ACRenderDebug {

    private static final Map<String, Integer> COUNTS = new ConcurrentHashMap<>();

    private ACRenderDebug() {
    }

    public static void log(String key, String message) {
        int n = COUNTS.merge(key, 1, Integer::sum);
        if (n <= 5 || n % 200 == 0) {
            AlexsCaves.LOGGER.info("[AC-RENDER-DEBUG] {} #{}: {}", key, n, message);
        }
    }
}
