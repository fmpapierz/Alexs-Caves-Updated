package com.github.alexmodguy.alexscaves.server.block;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by Alex's Caves blocks that have a custom axe-strip result (e.g. the candy-cane and
 * thornwood/pewen logs), replacing per-loader {@code Block.getToolModifiedState} overrides.
 *
 * <p>Each loader wires this to its native strip path: NeoForge via {@code BlockToolModificationEvent},
 * Fabric via an {@code AxeItem} mixin.
 */
public interface ICustomStrippable {

    /**
     * @return the stripped {@link BlockState}, or {@code null} if this block/context should not strip
     */
    BlockState getAxeStrippedState(BlockState state, UseOnContext context);
}
