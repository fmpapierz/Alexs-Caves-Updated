package com.github.alexmodguy.alexscaves.server.entity;

/**
 * Provides enum extension parameters for custom MobCategory values.
 * Referenced by enumextensions.json.
 *
 * 26.2 MobCategory declared constructor:
 *   MobCategory(String name, String debugAbbreviation, int max, boolean isFriendly, boolean isPersistent, int despawnDistance)
 *   index 0: String name
 *   index 1: String debugAbbreviation   (NEW in 26.2)
 *   index 2: int max
 *   index 3: boolean isFriendly
 *   index 4: boolean isPersistent
 *   index 5: int despawnDistance
 */
@SuppressWarnings("unused") // Referenced by enumextensions.json
public class ACMobCategoryEnumParams {

    public static Object getCaveCreatureParameter(int idx, Class<?> type) {
        return switch (idx) {
            case 0 -> "alexscaves:cave_creature"; // name
            case 1 -> "accv";                      // debugAbbreviation (NEW in 26.2)
            case 2 -> 10;                          // max spawn count
            case 3 -> true;                        // isFriendly
            case 4 -> true;                        // isPersistent
            case 5 -> 128;                         // despawnDistance
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        };
    }

    public static Object getDeepSeaCreatureParameter(int idx, Class<?> type) {
        return switch (idx) {
            case 0 -> "alexscaves:deep_sea_creature"; // name
            case 1 -> "adsc";                          // debugAbbreviation (NEW in 26.2)
            case 2 -> 20;                              // max spawn count
            case 3 -> true;                            // isFriendly
            case 4 -> false;                           // isPersistent (different from cave creature)
            case 5 -> 128;                             // despawnDistance
            default -> throw new IllegalArgumentException("Unexpected parameter index: " + idx);
        };
    }
}
