package com.github.alexmodguy.alexscaves.platform.services;

import net.minecraft.world.item.ItemStack;

/**
 * Loader-agnostic query of tool/item abilities — abstracts NeoForge's {@code ItemAbilities} /
 * {@code ItemStack.canPerformAction}. Resolved via
 * {@link com.github.alexmodguy.alexscaves.platform.Services#ITEM_ABILITY}.
 *
 * <p>Only the standalone <em>checks</em> are covered here. The NeoForge extension-point
 * <em>overrides</em> ({@code Block.getToolModifiedState}, {@code Item.canPerformAction}) are not
 * service-shaped and stay loader-specific (Fabric will use {@code StrippableBlockRegistry} + mixins).
 */
public interface IItemAbilityService {

    /** A subset of tool actions Alex's Caves queries. */
    enum Ability {
        AXE_STRIP,
        AXE_SCRAPE,
        FISHING_ROD_CAST
    }

    boolean canPerformAction(ItemStack stack, Ability ability);
}
