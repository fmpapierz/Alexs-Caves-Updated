package com.github.alexmodguy.alexscaves.server.block;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Loader-agnostic replacements for NeoForge's {@code IBlockStateExtension} sticky-block helpers, which are not
 * visible to the shared module (and absent on Fabric). Mirrors vanilla slime/honey stickiness: slime and honey are
 * sticky, but they do not stick to each other.
 */
public final class ACBlockHelper {

    private ACBlockHelper() {
    }

    public static boolean isStickyBlock(BlockState state) {
        return state.is(Blocks.SLIME_BLOCK) || state.is(Blocks.HONEY_BLOCK);
    }

    public static boolean canStickTo(BlockState state, BlockState other) {
        if (state.is(Blocks.HONEY_BLOCK) && other.is(Blocks.SLIME_BLOCK)) {
            return false;
        }
        if (state.is(Blocks.SLIME_BLOCK) && other.is(Blocks.HONEY_BLOCK)) {
            return false;
        }
        return isStickyBlock(state) || isStickyBlock(other);
    }
}
