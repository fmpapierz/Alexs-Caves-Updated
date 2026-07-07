package com.github.alexmodguy.alexscaves.server.level.structure.processor;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import javax.annotation.Nullable;

public class SodaBottleProcessor implements StructureProcessor {

    public static final SodaBottleProcessor INSTANCE = new SodaBottleProcessor();

    public static final MapCodec<SodaBottleProcessor> CODEC = MapCodec.unit(() -> {
        return SodaBottleProcessor.INSTANCE;
    });

    public SodaBottleProcessor() {
    }

    @Nullable
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader levelReader, BlockPos blockPosUnused, BlockPos pos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
        BlockState in = info.state();
        if(in.is(Blocks.CONCRETE.pick(DyeColor.PURPLE))){
            return new StructureTemplate.StructureBlockInfo(info.pos(), ACBlockRegistry.PURPLE_SODA.get().defaultBlockState(), info.nbt());
        }else if(in.is(Blocks.CONCRETE.pick(DyeColor.ORANGE))){
            return new StructureTemplate.StructureBlockInfo(info.pos(), ACBlockRegistry.PURPLE_SODA.get().defaultBlockState(), info.nbt());
        }
        return info;
    }

    @Override
    public MapCodec<? extends StructureProcessor> codec() {
        return CODEC;
    }
}
