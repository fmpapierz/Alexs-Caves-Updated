package com.github.alexmodguy.alexscaves.client.fog;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSampler;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DeepsightEffect;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;

public final class ACFogHandler {

    private ACFogHandler() {
    }

    public static void modifyFogPlanes(Camera camera, float partialTick, FogData data) {
        if (data == null) {
            return;
        }
        // 1.21.1 cancelled ViewportEvent.RenderFog and called setNear/FarPlaneDistance. 26.2 has no such
        // event: FogRenderer#setupFog picks one FogEnvironment, lets it fill a FogData, and returns it, so
        // both loaders hand this method that FogData at RETURN and the overrides are plain field writes —
        // last writer wins, nothing to cancel. environmentalStart/End are the pair the old near/far planes
        // map onto: the fog shader takes max(linear(environmentalStart..End), linear(renderDistance...)),
        // so shortening the environmental pair still wins over the render-distance fade the way cancelling
        // used to. They are also the right defaults to scale, since the environment has already filled them
        // from the camera's fog_start_distance / fog_end_distance attributes (this replaces the removed
        // RenderSystem.getShaderFogStart/End the original had to read back). The old
        // FogRenderer.FogMode.FOG_TERRAIN test becomes FogType.NONE on the camera: FogType only names the
        // vanilla camera fluids, so "in no fluid" is exactly the old terrain-fog case — and it is also what
        // AC's own acid/purple-soda fluids report, which is why those three branches return early.
        float defaultFarPlaneDistance = data.environmentalEnd;
        float defaultNearPlaneDistance = data.environmentalStart;

        Entity player = Minecraft.getInstance().getCameraEntity();
        FluidState fluidstate = player.level().getFluidState(camera.blockPosition());
        BlockState blockState = player.level().getBlockState(camera.blockPosition());
        if (!fluidstate.isEmpty()
                && ACFluidRegistry.isAcid(fluidstate)) {
            float farness = 10.0F;
            if (Minecraft.getInstance().player.hasEffect(ACEffectRegistry.DEEPSIGHT)) {
                farness *= 1.0F + 1.5F
                        * DeepsightEffect.getIntensity(Minecraft.getInstance().player, partialTick);
            }
            data.environmentalEnd = farness;
            data.environmentalStart = 0.0F;
            return;
        }
        if (!fluidstate.isEmpty()
                && ACFluidRegistry.isPurpleSoda(fluidstate)) {
            float farness = 20.0F;
            float nearness = -8.0F;
            if (Minecraft.getInstance().player.hasEffect(ACEffectRegistry.DEEPSIGHT)) {
                float f = DeepsightEffect.getIntensity(Minecraft.getInstance().player, partialTick);
                farness *= 1.0F + 1.5F * f;
                nearness *= 1.0F - f;
            }
            data.environmentalEnd = farness;
            data.environmentalStart = nearness;
            return;
        }
        if (blockState.is(ACBlockRegistry.PRIMAL_MAGMA.get())
                || blockState.is(ACBlockRegistry.FISSURE_PRIMAL_MAGMA.get())) {
            float farness = 2.0F;
            if (Minecraft.getInstance().player.hasEffect(ACEffectRegistry.DEEPSIGHT)) {
                farness *= 1.0F + 1.5F
                        * DeepsightEffect.getIntensity(Minecraft.getInstance().player, partialTick);
            }
            data.environmentalEnd = farness;
            data.environmentalStart = 0.0F;
            return;
        }
        if (camera.getFluidInCamera() == FogType.WATER
                && AlexsCaves.CLIENT_CONFIG.biomeWaterFogOverrides.get()) {
            float farness = ClientProxy.lastSampledWaterFogFarness;
            if (Minecraft.getInstance().player.hasEffect(ACEffectRegistry.DEEPSIGHT)) {
                farness *= 1.0F + 1.5F
                        * DeepsightEffect.getIntensity(Minecraft.getInstance().player, partialTick);
            }
            if (farness != 1.0F) {
                data.environmentalEnd = defaultFarPlaneDistance * farness;
            }
        } else if (camera.getFluidInCamera() == FogType.NONE
                && AlexsCaves.CLIENT_CONFIG.biomeSkyFogOverrides.get()) {
            float nearness = ClientProxy.lastSampledFogNearness;
            float primordialBossAmount = AlexsCaves.PROXY.getPrimordialBossActiveAmount(partialTick);
            boolean flag = Math.abs(nearness) - 1.0F < 0.01F;
            if (primordialBossAmount > 0.0F) {
                flag = true;
                nearness *= (1.0F - primordialBossAmount * 0.75F);
            }
            if (flag) {
                data.environmentalStart = defaultNearPlaneDistance * nearness;
            }
        }
    }

    public static void modifyFogColor(Camera camera, float partialTick, Vector4f color) {
        Entity player = Minecraft.getInstance().player;
        BlockState blockState = player.level().getBlockState(camera.blockPosition());
        // 1.21.1 asked the player for getEyeInFluidType(); NeoForge's FluidType system, and with it that
        // extension method, is gone in 26.2 and vanilla FogType names only water/lava/powder snow, so AC's
        // acid and purple soda cannot be identified through it. The fluid state at the camera block is the
        // equivalent test — Camera#blockPosition is the block the eye is in, and it is the same lookup
        // modifyFogPlanes above already uses to pick these branches, so the two stay in agreement.
        FluidState eyeFluid = player.level().getFluidState(camera.blockPosition());
        if (blockState.is(ACBlockRegistry.PRIMAL_MAGMA.get())
                || blockState.is(ACBlockRegistry.FISSURE_PRIMAL_MAGMA.get())) {
            color.x = 1F;
            color.y = 0.4F;
            color.z = (float) (0);
        } else if (!eyeFluid.isEmpty()
                && ACFluidRegistry.isAcid(eyeFluid)) {
            color.x = (float) (0);
            color.y = (float) (1);
            color.z = (float) (0);
        } else if (!eyeFluid.isEmpty()
                && ACFluidRegistry.isPurpleSoda(eyeFluid)) {
            color.x = 0.6F;
            color.y = 0.1F;
            color.z = 0.85F;
        } else if (camera.getFluidInCamera() == FogType.NONE
                && AlexsCaves.CLIENT_CONFIG.biomeSkyFogOverrides.get()) {
            // The per-biome fog and water-fog colours are no longer blended here: 26.2 moved them to the
            // minecraft:visual/fog_color and minecraft:visual/water_fog_color environment attributes, which
            // the biome JSONs now declare and vanilla samples through Camera.attributeProbe() before this
            // runs. Only the primordial-boss tint is still AC's to apply.
            float primordialBossAmount = AlexsCaves.PROXY.getPrimordialBossActiveAmount(partialTick);
            if (primordialBossAmount > 0.0F) {
                color.x = (0.8F - color.x) * primordialBossAmount + color.x;
                color.y = (0.2F - color.y) * primordialBossAmount + color.y;
                color.z = (0.15F - color.z) * primordialBossAmount + color.z;
            }
        }
    }

    public static float calculateBiomeFogNearness(Entity player) {
        int i = Minecraft.getInstance().options.biomeBlendRadius().get();
        float nearness;
        if (i == 0) {
            nearness = ACBiomeRegistry.getBiomeFogNearness(player.level().getBiome(player.blockPosition()));
        } else {
            nearness = BiomeSampler.sampleBiomesFloat(player.level(), player.position(),
                    ACBiomeRegistry::getBiomeFogNearness);
        }
        return nearness;
    }

    public static float calculateBiomeWaterFogFarness(Entity player) {
        int i = Minecraft.getInstance().options.biomeBlendRadius().get();
        float farness;
        if (i == 0) {
            farness = ACBiomeRegistry.getBiomeWaterFogFarness(player.level().getBiome(player.blockPosition()));
        } else {
            farness = BiomeSampler.sampleBiomesFloat(player.level(), player.position(),
                    ACBiomeRegistry::getBiomeWaterFogFarness);
        }
        return farness;
    }

}
