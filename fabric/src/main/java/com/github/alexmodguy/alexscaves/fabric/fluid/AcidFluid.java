package com.github.alexmodguy.alexscaves.fabric.fluid;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.Optional;

/**
 * Fabric acid fluid. NeoForge implements acid via {@code BaseFlowingFluid} + {@code FluidType}; Fabric has neither,
 * so this mirrors vanilla {@code WaterFluid}/{@code LavaFluid} (a {@link FlowingFluid} with static Source + Flowing
 * subclasses). The still/flowing instances are created + registered in {@link FabricFluids} and exposed through the
 * common {@link ACFluidRegistry} suppliers. Entity behavior lives elsewhere: swim physics, drowning and current
 * push come from the {@code EntityACFluidsMixin}/{@code LivingEntityACFluidsMixin} pair keyed on the {@code c:acid}
 * tag, fluid-mixing conversions from {@code LiquidBlockMixin} + the shared {@code ACFluidInteractions}, and
 * damage-on-contact from {@code AcidBlock#entityInside} in common.
 */
public abstract class AcidFluid extends FlowingFluid {

    @Override
    public Fluid getFlowing() {
        return ACFluidRegistry.ACID_FLUID_FLOWING.get();
    }

    @Override
    public Fluid getSource() {
        return ACFluidRegistry.ACID_FLUID_SOURCE.get();
    }

    @Override
    public Item getBucket() {
        return ACItemRegistry.ACID_BUCKET.get();
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    public int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    public BlockState createLegacyBlock(FluidState fluidState) {
        return ACBlockRegistry.ACID.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(fluidState));
    }

    @Override
    public boolean isSame(Fluid other) {
        return ACFluidRegistry.isAcid(other);
    }

    @Override
    public int getDropOff(LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 5;
    }

    @Override
    public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
        return direction == Direction.DOWN && !isSame(other);
    }

    @Override
    protected float getExplosionResistance() {
        return 100.0F;
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.of(ACSoundRegistry.ACID_SUBMERGE.get());
    }

    public static class Flowing extends AcidFluid {
        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState fluidState) {
            return fluidState.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState fluidState) {
            return false;
        }
    }

    public static class Source extends AcidFluid {
        @Override
        public int getAmount(FluidState fluidState) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState fluidState) {
            return true;
        }
    }
}
