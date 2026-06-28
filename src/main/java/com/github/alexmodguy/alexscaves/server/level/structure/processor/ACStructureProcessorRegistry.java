package com.github.alexmodguy.alexscaves.server.level.structure.processor;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ACStructureProcessorRegistry {

    public static final DeferredRegister<MapCodec<? extends StructureProcessor>> DEF_REG = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, AlexsCaves.MODID);

    public static final DeferredHolder<MapCodec<? extends StructureProcessor>, MapCodec<UndergroundCabinProcessor>> UNDERGROUND_CABIN = DEF_REG.register("underground_cabin", () -> UndergroundCabinProcessor.CODEC);
    public static final DeferredHolder<MapCodec<? extends StructureProcessor>, MapCodec<WhalefallProcessor>> WHALEFALL = DEF_REG.register("whalefall", () -> WhalefallProcessor.CODEC);
    public static final DeferredHolder<MapCodec<? extends StructureProcessor>, MapCodec<WhalefallProcessor>> WHALEFALL_SKULL = DEF_REG.register("whalefall_skull", () -> WhalefallProcessor.CODEC_SKULL);
    public static final DeferredHolder<MapCodec<? extends StructureProcessor>, MapCodec<LollipopProcessor>> LOLLIPOP = DEF_REG.register("lollipop", () -> LollipopProcessor.CODEC);
    public static final DeferredHolder<MapCodec<? extends StructureProcessor>, MapCodec<SodaBottleProcessor>> SODA_BOTTLE = DEF_REG.register("soda_bottle", () -> SodaBottleProcessor.CODEC);

}
