package com.github.alexmodguy.alexscaves.fabric.item;

import com.github.alexmodguy.alexscaves.platform.services.IItemAbilityService;
import com.github.alexmodguy.alexscaves.server.item.CandyCaneHookItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric implementation of {@link IItemAbilityService}. Fabric has no {@code ItemAbility} system, so
 * this approximates from the item type. Good enough for Alex's Caves' checks (is this an axe / a
 * fishing rod); refine if a check ever needs finer tool granularity.
 *
 * <p>The candy cane hook is listed alongside the vanilla rod because it is cast like one — NeoForge gets the same
 * answer from {@code CandyCaneHookItemMixin}, which overrides the loader's {@code canPerformAction} extension
 * point for that item.
 */
public class FabricItemAbilityService implements IItemAbilityService {

    @Override
    public boolean canPerformAction(ItemStack stack, Ability ability) {
        return switch (ability) {
            case AXE_STRIP, AXE_SCRAPE -> stack.getItem() instanceof AxeItem;
            case FISHING_ROD_CAST -> stack.getItem() instanceof FishingRodItem || stack.getItem() instanceof CandyCaneHookItem;
        };
    }
}
