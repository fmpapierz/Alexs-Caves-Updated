package com.github.alexmodguy.alexscaves.neoforge.item;

import com.github.alexmodguy.alexscaves.platform.services.IItemAbilityService;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** NeoForge implementation of {@link IItemAbilityService}, backed by {@code ItemAbilities}. */
public class NeoForgeItemAbilityService implements IItemAbilityService {

    @Override
    public boolean canPerformAction(ItemStack stack, Ability ability) {
        ItemAbility neoAbility = switch (ability) {
            case AXE_STRIP -> ItemAbilities.AXE_STRIP;
            case AXE_SCRAPE -> ItemAbilities.AXE_SCRAPE;
            case FISHING_ROD_CAST -> ItemAbilities.FISHING_ROD_CAST;
        };
        return stack.canPerformAction(neoAbility);
    }
}
