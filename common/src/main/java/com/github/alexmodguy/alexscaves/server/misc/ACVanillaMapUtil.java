package com.github.alexmodguy.alexscaves.server.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;

/**
 * Alex's Caves' own map decoration — the marker underground-cabin explorer maps put on their target.
 *
 * <p>1.20.1 needed a mixin to widen the {@code MapDecoration.Type} enum plus a hand-built quad in the client
 * proxy, because vanilla could not draw an icon for a type it did not know. In 26.2 {@code MapDecorationType} is
 * an ordinary code registry entry whose {@code assetId} is looked up on the {@code minecraft:map_decorations}
 * atlas, and that atlas's only source is the directory {@code textures/map/decorations} across <em>every</em>
 * namespace — so the sprite at {@code assets/alexscaves/textures/map/decorations/underground_cabin.png} is picked
 * up with no atlas JSON of our own, and vanilla's {@code MapRenderer} draws the icon and its label itself.
 */
public class ACVanillaMapUtil {

    public static final RegistrationProvider<MapDecorationType> DEF_REG =
            Registration.create(Registries.MAP_DECORATION_TYPE, AlexsCaves.MODID);

    /** The sprite this decoration is drawn with, and (path-wise) the decoration's own id. */
    public static final Identifier UNDERGROUND_CABIN_MAP_DECORATION_ID =
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "underground_cabin");

    /**
     * Shown on maps in item frames, tinted the grey the 1.20.1 enum entry used, counted like every other
     * exploration marker, and flagged as an exploration-map element so vanilla treats it like the mansion /
     * monument markers it replaces.
     */
    public static final RegistryObject<MapDecorationType, MapDecorationType> UNDERGROUND_CABIN =
            DEF_REG.register("underground_cabin", () ->
                    new MapDecorationType(UNDERGROUND_CABIN_MAP_DECORATION_ID, true, 0X6B6B6B, true, true));

    public static Holder<MapDecorationType> getUndergroundCabinDecoration() {
        return UNDERGROUND_CABIN.asHolder();
    }
}
