package com.github.alexmodguy.alexscaves.mixin.client;

import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BiomeAmbientSoundsHandler.class)
public abstract class BiomeAmbientSoundsHandlerMixin  {

    @Shadow @Final private LocalPlayer player;

    // 26.2: loopSounds map is now keyed by Holder<SoundEvent> (was Biome in 1.21.1)
    @Shadow @Final private Object2ObjectArrayMap<Holder<SoundEvent>, BiomeAmbientSoundsHandler.LoopSoundInstance> loopSounds;

    @Inject(method = "Lnet/minecraft/client/resources/sounds/BiomeAmbientSoundsHandler;tick()V",
            at = @At("TAIL"))
    private void ac_tick(CallbackInfo ci) {
        // 26.2: ambient loop is sourced from EnvironmentAttributeSystem (AMBIENT_SOUNDS) rather than Biome#getAmbientLoop
        Level level = this.player.level();
        AmbientSounds ambientSounds = level.environmentAttributes().getValue(EnvironmentAttributes.AMBIENT_SOUNDS, this.player.position());
        if (ambientSounds.loop().isPresent() && !player.isAlive()) {
            //fixes biome loop sounds playing after death and respawn
            this.loopSounds.values().forEach(BiomeAmbientSoundsHandler.LoopSoundInstance::fadeOut);
        }
    }
}
