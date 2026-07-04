package com.github.alexmodguy.alexscaves.server.misc;


public class ACLoadedMods {

    private static boolean distantHorizonsLoaded;
    private static boolean entityCullingLoaded;

    public static void afterAllModsLoaded(){
        distantHorizonsLoaded = com.github.alexmodguy.alexscaves.platform.Services.PLATFORM.isModLoaded("distanthorizons");
        entityCullingLoaded = com.github.alexmodguy.alexscaves.platform.Services.PLATFORM.isModLoaded("entityculling");
    }

    public static boolean isDistantHorizonsLoaded() {
        return distantHorizonsLoaded;
    }

    public static boolean isEntityCullingLoaded() {
        return entityCullingLoaded;
    }
}
