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
        // port of ClientProxy#processSkyColor, which 1.21.1 applied inside the ClientLevel#getSkyColor override:
        // the sky browns out while a Luxtructosaurus is fighting. A time-based layer is resolved once per tick,
        // hence partialTick 1.0F.
        out.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR,
                (skyColor, cacheTickId) -> ClientProxy.processSkyColor(skyColor, 1.0F));
    }

    // The third piece of the 1.21.1 override - blending the sky COLOUR towards the surrounding cave biomes' -
    // is deliberately absent, and is not a gap. It was AC doing by hand what 26.2 now does itself: per-biome
    // sky colour is the minecraft:visual/sky_color environment attribute, every AC cave biome JSON declares
    // one, and vanilla blends the neighbourhood through Camera#attributeProbe before any AC code runs. Only
    // the AC-specific half - forcing sky BRIGHTNESS and killing the sunrise tint, both above - still has to be
    // added as layers. See the matching note in ACClientTickHandler#onClientTick, which is why nothing writes
    // ClientProxy.acSkyOverrideColor any more.

    private static float ac_skyOverrideAmount() {
        return AlexsCaves.CLIENT_CONFIG.biomeSkyOverrides.get() ? ClientProxy.acSkyOverrideAmount : 0.0F;
    }
}
