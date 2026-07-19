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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

public final class ACFogHandler {

    private ACFogHandler() {
    }

    public static void modifyFogPlanes(Camera camera, float partialTick, FogData data) {
        if (data == null) {
            return;
        }
        // TODO(26.2-render): ViewportEvent.RenderFog is no longer cancellable and no longer exposes
        // a FogMode (getMode) in 26.2; fog is driven by FogData/FogEnvironment. The plane overrides
        // are applied directly via setFar/NearPlaneDistance (no setCanceled needed). Terrain fog is
        // detected as FogType.NONE in the camera. Defaults read from the event's current planes
        // instead of the removed RenderSystem.getShaderFogStart/End.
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
        // TODO(26.2-render): IEntityExtension.getEyeInFluidType() was removed in NeoForge 26.2;
        // detect the custom fluid the camera eye is in via the fluid state at the camera block.
        net.minecraft.world.level.material.FluidState eyeFluid = player.level()
                .getFluidState(camera.blockPosition());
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
