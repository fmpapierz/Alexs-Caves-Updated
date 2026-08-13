package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 26.2: ClientLevel#getSkyColor(Vec3,F) and #getSkyDarken(F) no longer exist; sky colour, sky light factor
// and the sunrise/sunset tint are all EnvironmentAttributes sampled off the camera's attribute probe.
// The cave-biome sky override is therefore re-expressed as extra attribute layers appended to the level's
// EnvironmentAttributeSystem - they run last, so they see the fully resolved vanilla value exactly like the
// old @Inject(at = RETURN) overrides did.
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {

    @Inject(
            method = "addEnvironmentAttributeLayers(Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;)Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;",
            at = @At("RETURN"))
    private void ac_addSkyOverrideLayers(EnvironmentAttributeSystem.Builder builder, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> cir) {
        EnvironmentAttributeSystem.Builder out = cir.getReturnValue();
        // port of the old ClientLevel#getSkyDarken(F) override: cave biomes stay lit as if it were day.
        out.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (skyFactor, cacheTickId) -> {
            float override = ac_skyOverrideAmount();
            return override > 0.0F ? Math.max(skyFactor, override) : skyFactor;
        });
        // port of the "remove sunrises inside cave biomes" branch of the old LevelRenderer#renderSky override
        // (which scaled the sunrise colour's alpha by 1 - override). SkyRenderer#renderSunriseAndSunset skips
        // the draw entirely once the alpha reaches 0.
        out.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (color, cacheTickId) -> {
            float override = ac_skyOverrideAmount();
            return override > 0.0F ? ARGB.multiplyAlpha(color, 1.0F - override) : color;
        });
    }

    // NOTE(26.2-render): the third piece of the override - blending EnvironmentAttributes.SKY_COLOR towards
    // ClientProxy.acSkyOverrideColor by acSkyOverrideAmount - is NOT wired up here, because nothing populates
    // acSkyOverrideColor any more: ACClientTickHandler#onClientTick still carries a TODO(26.2-render) where it
    // used to read Biome#getSkyColor (removed in 26.2; per-biome sky colour is now an EnvironmentAttribute on
    // the biome), so the field is permanently Vec3.ZERO and a layer added now would paint every cave-biome sky
    // black. Once ACClientTickHandler samples the colour again (via ACBiomeRegistry, or by dropping
    // acSkyOverrideColor and reading EnvironmentAttributes.SKY_COLOR off AC's own biomes), the layer is:
    //     out.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (skyColor, cacheTickId) -> {
    //         float override = ac_skyOverrideAmount();
    //         return override <= 0.0F ? skyColor
    //                 : ARGB.srgbLerp(override, skyColor, ARGB.color(ClientProxy.processSkyColor(ClientProxy.acSkyOverrideColor, 1.0F)));
    //     });
    // ClientProxy.processSkyColor (the primordial-boss darkening) has no home until then either.

    private static float ac_skyOverrideAmount() {
        return AlexsCaves.CLIENT_CONFIG.biomeSkyOverrides.get() ? ClientProxy.acSkyOverrideAmount : 0.0F;
    }
}
