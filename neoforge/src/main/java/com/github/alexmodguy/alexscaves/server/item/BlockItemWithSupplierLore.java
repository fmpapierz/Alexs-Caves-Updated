package com.github.alexmodguy.alexscaves.server.item;
import java.util.function.Supplier;

import com.github.alexmodguy.alexscaves.citadel.item.BlockItemWithSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class BlockItemWithSupplierLore extends BlockItemWithSupplier {

    private final Supplier<Block> block;

    public BlockItemWithSupplierLore(Supplier<Block> blockSupplier, Properties props) {
        super(blockSupplier, props);
        this.block = blockSupplier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(block.get());
        String blockName = blockId.getNamespace() + "." + blockId.getPath();
        tooltip.accept(Component.translatable("block." + blockName + ".desc").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltip, flagIn);
    }
}
