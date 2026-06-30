package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin extends Level {

    // 26.2: Level constructor dropped the Supplier<ProfilerFiller> param
    protected ClientLevelMixin(WritableLevelData p_270739_, ResourceKey<Level> p_270683_, RegistryAccess p_270200_, Holder<DimensionType> p_270240_, boolean p_270904_, boolean p_270470_, long p_270248_, int p_270466_) {
        super(p_270739_, p_270683_, p_270200_, p_270240_, p_270904_, p_270470_, p_270248_, p_270466_);
    }

    // TODO(26.2-render): ClientLevel#getSkyColor(Vec3,F) and #getSkyDarken(F) were REMOVED in 26.2.
    // Sky color/darken are now driven by the EnvironmentAttributeSystem (EnvironmentAttributes.SKY_COLOR /
    // SKY_LIGHT_FACTOR), populated via ClientLevel#registerEnvironmentAttributeProcessors. The cave-biome sky
    // override below must be reimplemented by registering an environment-attribute processor (cross-cutting),
    // not via these mixins. Original logic preserved here for reference:
    //
    //  getSkyColor override:
    //    if (biomeSkyOverrides && acSkyOverrideAmount > 0) {
    //        Vec3 prev = <current>;
    //        Vec3 sampled = ClientProxy.processSkyColor(ClientProxy.acSkyOverrideColor, partialTick);
    //        return prev.add(sampled.subtract(prev).scale(acSkyOverrideAmount));
    //    }
    //
    //  getSkyDarken override:
    //    if (biomeSkyOverrides && acSkyOverrideAmount > 0) {
    //        return Math.max(skyDarken, acSkyOverrideAmount);
    //    }
}
