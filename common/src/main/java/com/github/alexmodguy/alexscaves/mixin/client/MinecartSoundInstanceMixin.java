package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.server.entity.util.MinecartAccessor;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.MinecartSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecartSoundInstance.class)
public abstract class MinecartSoundInstanceMixin extends AbstractTickableSoundInstance {

    @Shadow
    @Final
    private AbstractMinecart minecart;

    protected MinecartSoundInstanceMixin(SoundEvent soundEvent, SoundSource soundSource, RandomSource randomSource) {
        super(soundEvent, soundSource, randomSource);
    }

    @Inject(
            method = {"Lnet/minecraft/client/resources/sounds/MinecartSoundInstance;tick()V"},
            remap = true,
            at = @At(value = "HEAD"),
            cancellable = true
    )
    public void ac_tick(CallbackInfo ci) {
        // instanceof, NOT a cast: this mixin is in :common so it runs on both loaders, but the duck it needs is
        // implemented by AbstractMinecartMixin, which currently exists only in :neoforge. On Fabric no minecart
        // implements MinecartAccessor and an unconditional cast is a hard ClassCastException crash the first time
        // any minecart makes a sound. Degrade to "not on a maglev rail" instead, which is the truth there anyway.
        if (minecart instanceof MinecartAccessor accessor && accessor.isOnMagLevRail()) {
            volume = 0.0F;
            ci.cancel();
        }
    }
}
