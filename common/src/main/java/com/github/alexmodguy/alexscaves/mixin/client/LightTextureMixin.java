package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DeepsightEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 26.2: LightTexture was replaced by Lightmap. The per-pixel CPU loop (updateLightTexture(F)) is gone - the
// 16x16 lightmap is now built by assets/minecraft/shaders/core/lightmap.fsh from a handful of uniforms
// carried on LightmapRenderState. Both AC insertions that lived inside that loop are re-expressed as edits to
// LightmapRenderState, applied at the head of Lightmap#render (the last point before the state is packed into
// the lightmap UBO, and after LightmapRenderStateExtractor#extract has freshly written every field).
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
            float f = ac_ambientLightAmount();
            float primordialBossAmount = AlexsCaves.PROXY.getPrimordialBossActiveAmount(ac_partialTick());
            float light = f + cir.getReturnValue();
            if (primordialBossAmount > 0.0F) {
                cir.setReturnValue(Math.max(0.0F, light - primordialBossAmount * 0.06F));
            } else if (f != 0) {
                cir.setReturnValue(light);
            }
        }
    }

    @Inject(
            method = {"Lnet/minecraft/client/renderer/Lightmap;render(Lnet/minecraft/client/renderer/state/LightmapRenderState;)V"},
            remap = true,
            at = @At(value = "HEAD")
    )
    private void ac_render(LightmapRenderState renderState, CallbackInfo ci) {
        // The extractor only rewrites the state's fields on frames where needsUpdate is set (once per client
        // tick), and vanilla only re-uploads the UBO on those frames. Editing the state on any other frame
        // would compound our own multiplications into the next upload.
        if (!renderState.needsUpdate) {
            return;
        }
        if (AlexsCaves.CLIENT_CONFIG.biomeAmbientLight.get()) {
            // Was: the LightTexture#getBrightness injection above, which the 1.21.1 lightmap loop called for
            // both the sky and the block ramp, so it lifted the whole lightmap by f. In 26.2 that ramp lives
            // in GLSL (get_brightness) and getBrightness(DimensionType,int) only feeds the vignette, the
            // underwater overlay and the underwater-leash alpha, so the world half of the lift has to be added
            // here instead. lightmap.fsh computes
            //     color = max(AmbientColor, NightVisionColor * NightVisionFactor)
            //           + SkyLightColor * get_brightness(sky) * SkyFactor
            //           + BlockLightColor * get_brightness(block) * BlockFactor
            // so adding f to both ramps is worth f * (SkyFactor * skyLightColor + BlockFactor * blockLightTint)
            // of extra light; AmbientColor is the only additive term available, so it goes there.
            float f = ac_ambientLightAmount();
            float primordialBossAmount = AlexsCaves.PROXY.getPrimordialBossActiveAmount(ac_partialTick());
            float lift = primordialBossAmount > 0.0F ? f - primordialBossAmount * 0.06F : f;
            if (lift != 0.0F) {
                Vector3fc sky = renderState.skyLightColor;
                Vector3fc block = renderState.blockLightTint;
                float skyFactor = renderState.skyFactor;
                float blockFactor = renderState.blockFactor;
                Vector3fc ambient = renderState.ambientColor;
                renderState.ambientColor = new Vector3f(
                        Mth.clamp(ambient.x() + lift * (skyFactor * sky.x() + blockFactor * block.x()), 0.0F, 1.0F),
                        Mth.clamp(ambient.y() + lift * (skyFactor * sky.y() + blockFactor * block.y()), 0.0F, 1.0F),
                        Mth.clamp(ambient.z() + lift * (skyFactor * sky.z() + blockFactor * block.z()), 0.0F, 1.0F));
            }
            // Was: f14 = Mth.clamp(gamma + biomeAmbientLight, 0, 1) inside updateLightTexture. BrightnessFactor
            // is the same knob (the mix towards notGamma) and vanilla already folds the darkness effect into it,
            // exactly like the old `Math.max(0, f14 - f3)`.
            // Deliberate change: the 1.21.1 code only reached this line when biomeAmbientLightColoring was on,
            // because it sat inside the coloring-gated override. It is gated on biomeAmbientLight here, which is
            // the config that actually describes it.
            renderState.brightness = Mth.clamp(renderState.brightness + ac_rawBiomeAmbientLight(), 0.0F, 1.0F);
        }
        if (AlexsCaves.CLIENT_CONFIG.biomeAmbientLightColoring.get()) {
            // Was: applyACLightingColors, which multiplied every finished lightmap pixel by the biome light
            // colour. Every colour that feeds the shader's sum gets the tint instead; the night vision colour is
            // left alone, as it was applied after the tint in 1.21.1 too.
            Vec3 tint = ClientProxy.lastBiomeLightColorPrev.add(
                    ClientProxy.lastBiomeLightColor.subtract(ClientProxy.lastBiomeLightColorPrev).scale(ac_partialTick()));
            // ClientProxy.lastBiomeLightColor starts at Vec3.ZERO and is only filled in on the first client tick
            // with a camera entity; no biome resolves to black, so a black tint means "not sampled yet".
            if (tint.lengthSqr() > 1.0E-6D) {
                renderState.blockLightTint = ac_tint(renderState.blockLightTint, tint);
                renderState.skyLightColor = ac_tint(renderState.skyLightColor, tint);
                renderState.ambientColor = ac_tint(renderState.ambientColor, tint);
            }
        }
    }

    private static Vector3fc ac_tint(Vector3fc color, Vec3 tint) {
        return new Vector3f((float) (color.x() * tint.x), (float) (color.y() * tint.y), (float) (color.z() * tint.z));
    }

    private static float ac_partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
    }

    private static float ac_rawBiomeAmbientLight() {
        return ClientProxy.lastBiomeAmbientLightAmountPrev
                + (ClientProxy.lastBiomeAmbientLightAmount - ClientProxy.lastBiomeAmbientLightAmountPrev) * ac_partialTick();
    }

    // the `f` of the 1.21.1 LightTexture#getBrightness injection: biome ambient light, floored while the camera
    // is possessed or the viewer has Darkness Incarnate, plus the underwater Deepsight bonus.
    private static float ac_ambientLightAmount() {
        float f = ac_rawBiomeAmbientLight();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getCameraEntity() instanceof PossessesCamera
                || minecraft.getCameraEntity() instanceof LivingEntity afflicted && afflicted.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE)) {
            f = Math.max(f, 0.35F);
        }
        LocalPlayer player = minecraft.player;
        if (player != null && player.hasEffect(ACEffectRegistry.DEEPSIGHT) && player.isUnderWater()) {
            f = Math.min(1.0F, f + 0.05F * DeepsightEffect.getIntensity(player, ac_partialTick()));
        }
        return f;
    }
}
