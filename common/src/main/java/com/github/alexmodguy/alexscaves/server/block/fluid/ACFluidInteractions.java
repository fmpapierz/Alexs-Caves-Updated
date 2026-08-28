package com.github.alexmodguy.alexscaves.server.block.fluid;

import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;

/**
 * AC's fluid-meets-fluid conversions, loader-agnostic: acid+water = mud, acid+lava = radrock,
 * soda+water = blue rock candy, soda+lava = orange rock candy, soda+acid = green rock candy — each pair in both
 * flow directions, converting the fluid the interaction is evaluated AT (the one that arrived second).
 *
 * <p>NeoForge registers the same table into its {@code FluidInteractionRegistry}
 * ({@code NeoForgeFluids.postInit}), which its patched {@code LiquidBlock} consults. Fabric calls
 * {@link #tryInteraction} from a mixin at the head of vanilla {@code LiquidBlock#shouldSpreadLiquid} — the exact
 * spot vanilla runs its own lava+water mixing from {@code onPlace}/{@code neighborChanged}.
 */
public final class ACFluidInteractions {

    private ACFluidInteractions() {
    }

    /**
     * Checks the fluid at {@code pos} against its flow-direction neighbours (the same
     * {@code POSSIBLE_FLOW_DIRECTIONS} sweep vanilla's lava+water mixing uses) and performs the first matching
     * AC conversion: the block at {@code pos} is replaced and the vanilla fizz level event plays.
     *
     * @return {@code true} if a conversion happened (the caller must then skip scheduling the fluid tick)
     */
    public static boolean tryInteraction(Level level, BlockPos pos) {
        FluidState self = level.getFluidState(pos);
        if (self.isEmpty()) {
            return false;
        }
        for (Direction direction : LiquidBlock.POSSIBLE_FLOW_DIRECTIONS) {
            BlockPos neighborPos = pos.relative(direction.getOpposite());
            FluidState neighbor = level.getFluidState(neighborPos);
            if (neighbor.isEmpty()) {
                continue;
            }
            Block result = interactionResult(self, neighbor);
            if (result != null) {
                level.setBlockAndUpdate(pos, result.defaultBlockState());
                level.levelEvent(1501, pos, 0);
                return true;
            }
        }
        return false;
    }

    /** The block the fluid at the evaluated position turns into when touching the given neighbour, or null. */
    private static Block interactionResult(FluidState self, FluidState neighbor) {
        if (ACFluidRegistry.isAcid(self)) {
            if (neighbor.is(FluidTags.WATER)) {
                return Blocks.MUD;
            }
            if (neighbor.is(FluidTags.LAVA)) {
                return ACBlockRegistry.RADROCK.get();
            }
            if (ACFluidRegistry.isPurpleSoda(neighbor)) {
                return ACBlockRegistry.GREEN_ROCK_CANDY.get();
            }
        } else if (ACFluidRegistry.isPurpleSoda(self)) {
            if (neighbor.is(FluidTags.WATER)) {
                return ACBlockRegistry.BLUE_ROCK_CANDY.get();
            }
            if (neighbor.is(FluidTags.LAVA)) {
                return ACBlockRegistry.ORANGE_ROCK_CANDY.get();
            }
            if (ACFluidRegistry.isAcid(neighbor)) {
                return ACBlockRegistry.GREEN_ROCK_CANDY.get();
            }
        } else if (self.is(FluidTags.WATER)) {
            if (ACFluidRegistry.isAcid(neighbor)) {
                return Blocks.MUD;
            }
            if (ACFluidRegistry.isPurpleSoda(neighbor)) {
                return ACBlockRegistry.BLUE_ROCK_CANDY.get();
            }
        } else if (self.is(FluidTags.LAVA)) {
            if (ACFluidRegistry.isAcid(neighbor)) {
                return ACBlockRegistry.RADROCK.get();
            }
            if (ACFluidRegistry.isPurpleSoda(neighbor)) {
                return ACBlockRegistry.ORANGE_ROCK_CANDY.get();
            }
        }
        return null;
    }
}
