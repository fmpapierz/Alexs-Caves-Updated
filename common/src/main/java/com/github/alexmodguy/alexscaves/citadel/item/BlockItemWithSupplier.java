package com.github.alexmodguy.alexscaves.citadel.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.function.Supplier;

/**
 * Vendored from Citadel ({@code com.github.alexthe666.citadel.item.BlockItemWithSupplier}) for the
 * Alex's Caves multiloader split (Phase F). Citadel is NeoForge-only, so the subset of it that Alex's
 * Caves uses at compile time is copied into {@code :common} under this renamed package and shared by
 * both loaders. Behaviour is identical to the original.
 */
public class BlockItemWithSupplier extends BlockItem {

    private final Supplier<Block> blockSupplier;

    public BlockItemWithSupplier(Supplier<Block> blockSupplier, Properties props) {
        super(null, props);
        this.blockSupplier = blockSupplier;
    }

    @Override
    public Block getBlock() {
        return blockSupplier.get();
    }

    public boolean canFitInsideContainerItems() {
        return !(blockSupplier.get() instanceof ShulkerBoxBlock);
    }
}
