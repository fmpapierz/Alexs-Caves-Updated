package com.github.alexmodguy.alexscaves.client.sound;

import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.sounds.Music;

public class ACMusics {

    // 26.2: Music is now a final record(Holder<SoundEvent>, int, int, boolean); the old
    // ForgeMusic subclass that lazily resolved the SoundEvent is no longer possible.
    // RegistryObject exposes its Holder view via asHolder() (vanilla Holder is sealed).
    public static final Music LUXTRUCTOSAURUS_BOSS_MUSIC = new Music(ACSoundRegistry.LUXTRUCTOSAURUS_BOSS_MUSIC.asHolder(), 0, 0, true);
}
