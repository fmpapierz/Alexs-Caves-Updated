package com.github.alexmodguy.alexscaves.server.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.ItemAbilities;

import java.util.function.Function;

public class CandyCanePoleBlock extends CrossCollisionBlock {

    public CandyCanePoleBlock(BlockBehaviour.Properties properties) {
        super(2.0F, 2.0F, 16.0F, 16.0F, 16.0F, properties.mapColor(MapColor.COLOR_RED).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY).instabreak().sound(ACSoundTypes.HARD_CANDY).dynamicShape());
        this.registerDefaultState(this.defaultBlockState().setValue(WATERLOGGED, false).setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
    }

    @Override
    protected MapCodec<? extends CrossCollisionBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected Function<BlockState, VoxelShape> makeShapes(float poleWidth, float connectorWidth, float poleHeight, float connectorYMin, float connectorYMax) {
        float f = 8.0F - poleWidth;
        float f1 = 8.0F + poleWidth;
        float f2 = 8.0F - connectorWidth;
        float f3 = 8.0F + connectorWidth;
        float upper = connectorYMax - 4.0F;
        VoxelShape post = Block.box((double)f, 0.0D, (double)f, (double)f1, (double)poleHeight, (double)f1);
        VoxelShape northArm = Block.box((double)f2, (double)upper, 0.0D, (double)f3, (double)connectorYMax, (double)f3);
        VoxelShape southArm = Block.box((double)f2, (double)upper, (double)f2, (double)f3, (double)connectorYMax, 16.0D);
        VoxelShape westArm = Block.box(0.0D, (double)upper, (double)f2, (double)f3, (double)connectorYMax, (double)f3);
        VoxelShape eastArm = Block.box((double)f2, (double)upper, (double)f2, 16.0D, (double)connectorYMax, (double)f3);
        return this.getShapeForEachState(state -> {
            VoxelShape shape = post;
            if (state.getValue(NORTH)) {
                shape = Shapes.or(shape, northArm);
            }
            if (state.getValue(SOUTH)) {
                shape = Shapes.or(shape, southArm);
            }
            if (state.getValue(WEST)) {
                shape = Shapes.or(shape, westArm);
            }
            if (state.getValue(EAST)) {
                shape = Shapes.or(shape, eastArm);
            }
            return shape;
        }, WATERLOGGED);
    }

    public boolean connectsTo(BlockGetter level, BlockPos ourPos, BlockPos posInQuestion) {
        BlockState stateAbove = level.getBlockState(ourPos.above());
        BlockState theirState = level.getBlockState(posInQuestion);
        BlockState stateAboveThem = level.getBlockState(posInQuestion.above());
        return theirState.getBlock() instanceof CandyCanePoleBlock && !(stateAbove.getBlock() instanceof CandyCanePoleBlock) && !(stateAboveThem.getBlock() instanceof CandyCanePoleBlock);
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter blockgetter = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
        BlockPos blockpos1 = blockpos.north();
        BlockPos blockpos2 = blockpos.east();
        BlockPos blockpos3 = blockpos.south();
        BlockPos blockpos4 = blockpos.west();
        return super.getStateForPlacement(context).setValue(NORTH, this.connectsTo(blockgetter, blockpos, blockpos1)).setValue(EAST, this.connectsTo(blockgetter, blockpos, blockpos2)).setValue(SOUTH, this.connectsTo(blockgetter, blockpos, blockpos3)).setValue(WEST, this.connectsTo(blockgetter, blockpos, blockpos4)).setValue(WATERLOGGED, Boolean.valueOf(fluidstate.getType() == Fluids.WATER));
    }

    public BlockState updateShape(BlockState blockState, LevelReader level, ScheduledTickAccess ticks, BlockPos ourPos, Direction direction, BlockPos updatePos, BlockState updateState, RandomSource random) {
        if (blockState.getValue(WATERLOGGED)) {
            ticks.scheduleTick(ourPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return direction.getAxis().getPlane() == Direction.Plane.HORIZONTAL ? blockState.setValue(PROPERTY_BY_DIRECTION.get(direction), this.connectsTo(level, ourPos, updatePos)) : super.updateShape(blockState, level, ticks, ourPos, direction, updatePos, updateState, random);
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, WEST, SOUTH, WATERLOGGED);
    }

    public static BooleanProperty getPropertyByDirection(Direction direction){
        return PROPERTY_BY_DIRECTION.get(direction);
    }

    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility toolAction, boolean simulate) {
        ItemStack itemStack = context.getItemInHand();
        if (!itemStack.canPerformAction(toolAction))
            return null;
        if (ItemAbilities.AXE_STRIP == toolAction && this == ACBlockRegistry.CANDY_CANE_POLE.get()) {
            return ACBlockRegistry.STRIPPED_CANDY_CANE_POLE.get().defaultBlockState().setValue(WATERLOGGED, state.getValue(WATERLOGGED)).setValue(NORTH, state.getValue(NORTH)).setValue(EAST, state.getValue(EAST)).setValue(WEST, state.getValue(WEST)).setValue(SOUTH, state.getValue(SOUTH));
        }
        return super.getToolModifiedState(state, context, toolAction, simulate);
    }
}
