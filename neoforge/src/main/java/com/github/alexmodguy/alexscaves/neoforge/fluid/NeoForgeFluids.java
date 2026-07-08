package com.github.alexmodguy.alexscaves.neoforge.fluid;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** NeoForge fluid registration (FluidType + BaseFlowingFluid, no Fabric equivalent). Wires the loader-agnostic
 *  {@link ACFluidRegistry} suppliers so common content resolves the fluids. */
public class NeoForgeFluids {

    public static final DeferredRegister<FluidType> FLUID_TYPE_DEF_REG = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, AlexsCaves.MODID);
    public static final DeferredRegister<Fluid> FLUID_DEF_REG = DeferredRegister.create(BuiltInRegistries.FLUID, AlexsCaves.MODID);

    private static BaseFlowingFluid.Properties acidProperties() {
        return new BaseFlowingFluid.Properties(ACID_FLUID_TYPE, ACID_FLUID_SOURCE, ACID_FLUID_FLOWING).bucket(ACItemRegistry.ACID_BUCKET).block(() -> (LiquidBlock) ACBlockRegistry.ACID.get());
    }

    private static BaseFlowingFluid.Properties purpleSodaProperties() {
        return new BaseFlowingFluid.Properties(PURPLE_SODA_FLUID_TYPE, PURPLE_SODA_FLUID_SOURCE, PURPLE_SODA_FLUID_FLOWING).bucket(ACItemRegistry.PURPLE_SODA_BUCKET).block(() -> (LiquidBlock) ACBlockRegistry.PURPLE_SODA.get());
    }

    public static final DeferredHolder<FluidType, FluidType> ACID_FLUID_TYPE = FLUID_TYPE_DEF_REG.register("acid", () -> new AcidFluidType(FluidType.Properties.create().lightLevel(5).density(1024).viscosity(1024).pathType(PathType.LAVA).adjacentPathType(PathType.DAMAGING_IN_NEIGHBOR).sound(SoundActions.BUCKET_EMPTY, ACSoundRegistry.ACID_UNSUBMERGE.get()).sound(SoundActions.BUCKET_FILL, ACSoundRegistry.ACID_SUBMERGE.get())));
    public static final DeferredHolder<Fluid, FlowingFluid> ACID_FLUID_SOURCE = FLUID_DEF_REG.register("acid", () -> new BaseFlowingFluid.Source(acidProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> ACID_FLUID_FLOWING = FLUID_DEF_REG.register("acid_flowing", () -> new BaseFlowingFluid.Flowing(acidProperties()));
    public static final DeferredHolder<FluidType, FluidType> PURPLE_SODA_FLUID_TYPE = FLUID_TYPE_DEF_REG.register("purple_soda", () -> new PurpleSodaFluidType(FluidType.Properties.create().density(1000).viscosity(1000).pathType(PathType.WATER).adjacentPathType(PathType.WATER_BORDER).sound(SoundActions.BUCKET_EMPTY, ACSoundRegistry.PURPLE_SODA_UNSUBMERGE.get()).sound(SoundActions.BUCKET_FILL, ACSoundRegistry.PURPLE_SODA_SUBMERGE.get())));
    public static final DeferredHolder<Fluid, FlowingFluid> PURPLE_SODA_FLUID_SOURCE = FLUID_DEF_REG.register("purple_soda", () -> new BaseFlowingFluid.Source(purpleSodaProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> PURPLE_SODA_FLUID_FLOWING = FLUID_DEF_REG.register("purple_soda_flowing", () -> new BaseFlowingFluid.Flowing(purpleSodaProperties()));

    public static void register(IEventBus bus) {
        FLUID_TYPE_DEF_REG.register(bus);
        FLUID_DEF_REG.register(bus);
        ACFluidRegistry.ACID_FLUID_SOURCE = ACID_FLUID_SOURCE::get;
        ACFluidRegistry.ACID_FLUID_FLOWING = ACID_FLUID_FLOWING::get;
        ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE = PURPLE_SODA_FLUID_SOURCE::get;
        ACFluidRegistry.PURPLE_SODA_FLUID_FLOWING = PURPLE_SODA_FLUID_FLOWING::get;
    }

    public static void postInit() {
        addInteraction(ACID_FLUID_TYPE.get(), NeoForgeMod.WATER_TYPE.value(), Blocks.MUD);
        addInteraction(ACID_FLUID_TYPE.get(), NeoForgeMod.LAVA_TYPE.value(), ACBlockRegistry.RADROCK.get());
        addInteraction(NeoForgeMod.WATER_TYPE.value(), ACID_FLUID_TYPE.get(), Blocks.MUD);
        addInteraction(NeoForgeMod.LAVA_TYPE.value(), ACID_FLUID_TYPE.get(), ACBlockRegistry.RADROCK.get());
        addInteraction(PURPLE_SODA_FLUID_TYPE.get(), NeoForgeMod.WATER_TYPE.value(), ACBlockRegistry.BLUE_ROCK_CANDY.get());
        addInteraction(PURPLE_SODA_FLUID_TYPE.get(), NeoForgeMod.LAVA_TYPE.value(), ACBlockRegistry.ORANGE_ROCK_CANDY.get());
        addInteraction(PURPLE_SODA_FLUID_TYPE.get(), ACID_FLUID_TYPE.get(), ACBlockRegistry.GREEN_ROCK_CANDY.get());
        addInteraction(NeoForgeMod.WATER_TYPE.value(), PURPLE_SODA_FLUID_TYPE.get(), ACBlockRegistry.BLUE_ROCK_CANDY.get());
        addInteraction(NeoForgeMod.LAVA_TYPE.value(), PURPLE_SODA_FLUID_TYPE.get(), ACBlockRegistry.ORANGE_ROCK_CANDY.get());
        addInteraction(ACID_FLUID_TYPE.get(), PURPLE_SODA_FLUID_TYPE.get(), ACBlockRegistry.GREEN_ROCK_CANDY.get());
    }

    private static void addInteraction(FluidType a, FluidType b, net.minecraft.world.level.block.Block result) {
        FluidInteractionRegistry.addInteraction(a, new FluidInteractionRegistry.InteractionInformation(b, fluidState -> result.defaultBlockState()));
    }
}
