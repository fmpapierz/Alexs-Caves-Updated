package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.item.CandyCaneHookItem;
import net.minecraft.world.item.ItemInstance;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Re-adds the NeoForge-only {@code IItemExtension#canPerformAction} override that was removed from the common
 * {@link CandyCaneHookItem} ({@code ItemAbility} has no vanilla/Fabric analogue). The hook advertises
 * {@code FISHING_ROD_CAST}, which is what makes blocks and mods that ask "can this be cast like a rod?" — bobber
 * dispensing, rod-driven interactions — treat it as one. Fabric answers the same question through
 * {@code FabricItemAbilityService}.
 */
@Mixin(CandyCaneHookItem.class)
public class CandyCaneHookItemMixin {

    public boolean canPerformAction(ItemInstance stack, ItemAbility itemAbility) {
        return ItemAbilities.FISHING_ROD_CAST.equals(itemAbility);
    }
}
