package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexthe666.citadel.item.BlockItemWithSupplier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Block item that renders via a BlockEntityWithoutLevelRenderer (ISTER).
 * In 26.2 the per-item {@code initializeClient}/{@code IClientItemExtensions} hook was removed;
 * client extensions are now registered through {@code RegisterClientExtensionsEvent} on the client.
 * The render properties for instances of this class are wired up there.
 */
public class BlockItemWithISTER extends BlockItemWithSupplier {

    public BlockItemWithISTER(DeferredHolder<Block, Block> blockSupplier, Properties props) {
        super(blockSupplier, props);
    }
}
