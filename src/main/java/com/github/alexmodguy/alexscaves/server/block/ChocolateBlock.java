package com.github.alexmodguy.alexscaves.server.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class ChocolateBlock extends RotatedPillarBlock {
    public ChocolateBlock(Properties properties) {
        super(properties);
    }

    public BlockState updateShape(BlockState blockState, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if(direction == Direction.UP && level.getBlockState(pos.above()).is(ACBlockRegistry.BLOCK_OF_FROSTING.get()) && blockState.getValue(AXIS) == Direction.Axis.Y){
            return  ACBlockRegistry.BLOCK_OF_FROSTED_CHOCOLATE.get().defaultBlockState();
        }
        return super.updateShape(blockState, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

}
