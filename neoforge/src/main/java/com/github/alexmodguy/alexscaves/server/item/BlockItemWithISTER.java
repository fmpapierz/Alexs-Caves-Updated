package com.github.alexmodguy.alexscaves.server.item;
import java.util.function.Supplier;

import com.github.alexmodguy.alexscaves.citadel.item.BlockItemWithSupplier;
import net.minecraft.world.level.block.Block;

/**
 * Block item that renders via a BlockEntityWithoutLevelRenderer (ISTER).
 * In 26.2 the per-item {@code initializeClient}/{@code IClientItemExtensions} hook was removed;
 * client extensions are now registered through {@code RegisterClientExtensionsEvent} on the client.
 * The render properties for instances of this class are wired up there.
 */
public class BlockItemWithISTER extends BlockItemWithSupplier {

    public BlockItemWithISTER(Supplier<Block> blockSupplier, Properties props) {
        super(blockSupplier, props);
    }
}
