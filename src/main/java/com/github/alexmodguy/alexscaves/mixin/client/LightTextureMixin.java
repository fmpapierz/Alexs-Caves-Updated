package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DeepsightEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 26.2: LightTexture was REMOVED and replaced by Lightmap (a GPU/UBO-based renderer driven by
// LightmapRenderState). The CPU-side per-pixel lightmap loop (updateLightTexture(F)) no longer exists,
// so the biome ambient-light *coloring* injection cannot be ported as a mixin - it must be reimplemented
// by populating LightmapRenderState via LightmapRenderStateExtractor (cross-cutting). Only the static
// getBrightness(DimensionType,int) survived, so the ambient-light *brightness* boost is retargeted onto
// Lightmap below.
@Mixin(value = Lightmap.class, priority = -100)
public abstract class LightTextureMixin {

    @Inject(
            method = {"Lnet/minecraft/client/renderer/Lightmap;getBrightness(Lnet/minecraft/world/level/dimension/DimensionType;I)F"},
            remap = true,
            cancellable = true,
            at = @At(value = "TAIL")
    )
    private static void ac_getBrightness(DimensionType dimensionType, int lightTextureIndex, CallbackInfoReturnable<Float> cir) {
        if (AlexsCaves.CLIENT_CONFIG.biomeAmbientLight.get()) {
            float f = ClientProxy.lastBiomeAmbientLightAmountPrev + (ClientProxy.lastBiomeAmbientLightAmount - ClientProxy.lastBiomeAmbientLightAmountPrev) * Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
            float primordialBossAmount = AlexsCaves.PROXY.getPrimordialBossActiveAmount(Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks());
            if (Minecraft.getInstance().getCameraEntity() instanceof PossessesCamera || Minecraft.getInstance().getCameraEntity() instanceof LivingEntity afflicted && afflicted.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE)) {
                f = Math.max(f, 0.35F);
            }
            if (Minecraft.getInstance().player.hasEffect(ACEffectRegistry.DEEPSIGHT) && Minecraft.getInstance().player.isUnderWater()) {
                f = Math.min(1.0F, f + 0.05F * DeepsightEffect.getIntensity(Minecraft.getInstance().player, Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks()));
            }
            float light = f + cir.getReturnValue();
            if(primordialBossAmount > 0.0F){
                cir.setReturnValue(Math.max(0.0F, light - primordialBossAmount * 0.06F));
            }else if (f != 0) {
                cir.setReturnValue(light);
            }
        }
    }

    // TODO(26.2-render): biome ambient-light *coloring* (the old updateLightTexture(F) override) cannot be
    // ported as a mixin - the CPU per-pixel lightmap loop is gone. Reimplement by writing the AC biome
    // light tint into LightmapRenderState (skyLightColor / blockLightTint / brightness) via
    // LightmapRenderStateExtractor, plus the gamma boost from ClientProxy.lastBiomeAmbientLightAmount.
    // Original logic (ClientProxy.lastBiomeLightColor lerp * pixel, and biomeAmbientLight gamma clamp)
    // preserved in git history (pre-26.2 LightTextureMixin).
}
