package com.github.alexmodguy.alexscaves.client.sound;

import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.sounds.Music;

public class ACMusics {

    // 26.2: Music is now a final record(Holder<SoundEvent>, int, int, boolean); the old
    // ForgeMusic subclass that lazily resolved the SoundEvent is no longer possible.
    // The DeferredHolder is itself a Holder<SoundEvent>, so it can be passed directly.
    public static final Music LUXTRUCTOSAURUS_BOSS_MUSIC = new Music(ACSoundRegistry.LUXTRUCTOSAURUS_BOSS_MUSIC, 0, 0, true);
}
