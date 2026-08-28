package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.citadel.client.tick.ClientTickRateTracker;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.sound.ACMusics;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(value = Minecraft.class, priority = -100)
public abstract class MinecraftMixin {

    @Shadow
    @Nullable
    public abstract Entity getCameraEntity();

    @Shadow @Nullable public LocalPlayer player;

    @Shadow @Final public Gui gui;

    @Shadow @Final public GameRenderer gameRenderer;

    @Inject(method = "Lnet/minecraft/client/Minecraft;startAttack()Z",
            at = @At("HEAD"),
            cancellable = true)
    private void ac_startAttack(CallbackInfoReturnable<Boolean> cir) {
        if (getCameraEntity() instanceof PossessesCamera) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "Lnet/minecraft/client/Minecraft;startUseItem()V",
            at = @At("HEAD"),
            cancellable = true)
    private void ac_startUseItem(CallbackInfo ci) {
        if (getCameraEntity() instanceof PossessesCamera) {
            ci.cancel();
        }
    }

    /**
     * Sugar rush's slow motion. {@code DeltaTracker.Timer} asks this for the length of a tick every frame and
     * divides the elapsed milliseconds by the answer, so scaling it here slows (or speeds) the whole client clock —
     * ticks and partial ticks alike. 1.21.1 got the same result by writing {@code timer.msPerTick} once per tick,
     * which 26.2 made final.
     *
     * <p>Scaling vanilla's answer rather than replacing it keeps {@code /tick rate} and the freeze/sprint state
     * composing normally: with no tick-rate modifier active the ratio is exactly 1.
     */
    @ModifyReturnValue(method = "getTickTargetMillis", at = @At("RETURN"), require = 1)
    private float ac_scaleTickTargetMillis(float original) {
        float clientTickRate = ClientTickRateTracker.getForClient(Minecraft.getInstance()).getClientTickRate();
        if (clientTickRate == ClientTickRateTracker.MS_PER_TICK) {
            return original;
        }
        return original * (clientTickRate / ClientTickRateTracker.MS_PER_TICK);
    }

    @Inject(method = "Lnet/minecraft/client/Minecraft;getSituationalMusic()Lnet/minecraft/sounds/Music;",
            at = @At("HEAD"),
            cancellable = true)
    private void ac_getSituationalMusic(CallbackInfoReturnable<Music> cir) {
        if(this.player != null){
            // 26.2: the boss overlay moved off Gui onto Gui.hud (net.minecraft.client.gui.Hud).
            if(this.gui.hud.getBossOverlay() != null && this.gui.hud.getBossOverlay().shouldPlayMusic() && ClientProxy.primordialBossActive){
                cir.setReturnValue(ACMusics.LUXTRUCTOSAURUS_BOSS_MUSIC);
            }else{
                Holder<Biome> holder = this.player.level().getBiome(this.player.blockPosition());
                if(holder.is(ACTagRegistry.OVERRIDE_ALL_VANILLA_MUSIC_IN)){
                    // 26.2: Biome#getBackgroundMusic() is gone — background music is an environment
                    // attribute now, sampled off the camera's probe. select(false, false) picks the plain
                    // default track, deliberately ignoring the creative/underwater variants, which is what
                    // "override ALL vanilla music" meant when this read holder.value().getBackgroundMusic().
                    BackgroundMusic backgroundMusic = this.gameRenderer.mainCamera()
                            .attributeProbe().getValue(EnvironmentAttributes.BACKGROUND_MUSIC, 1.0F);
                    cir.setReturnValue(backgroundMusic.select(false, false).orElse(Musics.GAME));
                }
            }
        }
    }
}
