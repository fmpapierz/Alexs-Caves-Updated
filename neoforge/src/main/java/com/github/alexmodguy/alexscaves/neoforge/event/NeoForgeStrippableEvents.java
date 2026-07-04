package com.github.alexmodguy.alexscaves.neoforge.event;

import com.github.alexmodguy.alexscaves.server.block.ICustomStrippable;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * NeoForge wiring for {@link ICustomStrippable}. Replaces the per-block {@code getToolModifiedState}
 * overrides with a single {@code BlockToolModificationEvent} handler, so the strippable blocks
 * themselves are loader-agnostic. (Fabric wires the same interface through an {@code AxeItem} mixin.)
 */
public class NeoForgeStrippableEvents {

    @SubscribeEvent
    public void onBlockToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() == ItemAbilities.AXE_STRIP
                && event.getState().getBlock() instanceof ICustomStrippable strippable) {
            BlockState stripped = strippable.getAxeStrippedState(event.getState(), event.getContext());
            if (stripped != null) {
                event.setFinalState(stripped);
            }
        }
    }
}
