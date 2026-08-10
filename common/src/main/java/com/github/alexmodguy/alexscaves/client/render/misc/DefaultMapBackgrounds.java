package com.github.alexmodguy.alexscaves.client.render.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;

public enum DefaultMapBackgrounds {

    DEFAULT,
    BORDER,
    WATER,
    FROZEN_OCEAN,
    PLAINS,
    DESERT,
    FOREST,
    JUNGLE,
    TAIGA,
    SNOWY,
    SNOWY_TAIGA,
    BADLANDS,
    MOUNTAIN,
    SNOWY_MOUNTAIN,
    ROOFED_FOREST,
    MUSHROOM,
    SWAMP,
    SAVANNA,
    ICE_SPIKES,
    BEACH,
    STONY_SHORE,
    DRIPSTONE_CAVES,
    LUSH_CAVES,
    DEEP_DARK,
    MAGNETIC_CAVES,
    PRIMORDIAL_CAVES,
    TOXIC_CAVES,
    ABYSSAL_CHASM,
    FORLORN_HOLLOWS,
    CANDY_CAVITY;

    private Identifier texture;

    private static final HashMap<Integer, NativeImage> IMAGE_CACHE = new HashMap<>();

    /**
     * These backgrounds are only ever sampled on the CPU, to build the cave map's DynamicTexture - they are never
     * bound as GPU textures. 26.2 no longer populates a SimpleTexture's contents synchronously at register() time,
     * so going through the texture manager left every pixel unread and the whole map drew black. Read the PNG
     * straight from the resource manager instead.
     */
    private static NativeImage getBackgroundImage(int id, Identifier resourceLocation) {
        if (IMAGE_CACHE.containsKey(id)) {
            return IMAGE_CACHE.get(id);
        }
        NativeImage image = null;
        try (InputStream inputStream = Minecraft.getInstance().getResourceManager().open(resourceLocation)) {
            image = NativeImage.read(inputStream);
        } catch (IOException exception) {
            AlexsCaves.LOGGER.error("Could not read cave map background {}", resourceLocation, exception);
        }
        IMAGE_CACHE.put(id, image);
        return image;
    }

    public int getMapColor(int u, int v) {
        if(texture == null){
            texture = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/map/" + this.name().toLowerCase(Locale.ROOT) + "_background.png");
        }
        NativeImage backgroundImage = getBackgroundImage(this.ordinal(), texture);
        return backgroundImage == null ? 0 : clampNativeImg(backgroundImage, u, v);
    }

    private static int clampNativeImg(NativeImage nativeImage, int u, int v) {
        // NativeImage#getPixelRGBA was renamed to #getPixel in 26.2 (now returns ARGB rather than ABGR).
        return nativeImage.getPixel(u % nativeImage.getWidth(), v % nativeImage.getHeight());
    }

}
