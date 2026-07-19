package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.fog.ACFogHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Drives AC's fog overrides on Fabric. NeoForge posts {@code ViewportEvent.RenderFog} from
 * {@code ClientHooks.onSetupFog}, the last statement of {@link FogRenderer#setupFog} before {@code return fog},
 * and {@code ViewportEvent.ComputeFogColor} from {@code ClientHooks.getFogColor}, the last statement of
 * {@code computeFogColor}. Both methods hold exactly one return instruction, so these two RETURN injections sit
 * on the same bytecode as NeoForge's patch calls and hand the shared handler the same objects: the
 * {@link FogData} that {@code setupFog} is about to return, and the caller's {@link Vector4f}.
 */
@Mixin(FogRenderer.class)
public class FogRendererMixin {

    @Inject(method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lnet/minecraft/client/renderer/fog/FogData;",
            at = @At("RETURN"))
    private void alexscaves$fogRender(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker,
                                      float darkenWorldAmount, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
        ACFogHandler.modifyFogPlanes(camera, deltaTracker.getGameTimeDeltaPartialTick(false), cir.getReturnValue());
    }

    @Inject(method = "computeFogColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IFLorg/joml/Vector4f;)V",
            at = @At("RETURN"))
    private void alexscaves$fogColor(Camera camera, float partialTicks, ClientLevel level, int renderDistance,
                                     float darkenWorldAmount, Vector4f dest, CallbackInfo ci) {
        ACFogHandler.modifyFogColor(camera, partialTicks, dest);
    }
}
