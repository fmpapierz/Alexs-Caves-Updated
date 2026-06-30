package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.living.SweetishFishEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.GummyColors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Consumer;

public class SweetishFishBucketItem extends ModFishBucketItem{

    private final GummyColors color;

    public SweetishFishBucketItem(Item.Properties properties, GummyColors color) {
        super(ACEntityRegistry.SWEETISH_FISH, ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE, properties.craftRemainder(Items.BUCKET).stacksTo(1));
        this.color = color;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        tooltip.accept(Component.translatable("item.alexscaves.sweetish_fish_bucket.desc_" + color.name().toLowerCase()).withStyle(ChatFormatting.GRAY));
    }

    protected void addExtraAttributes(Entity entity, ItemStack stack) {
        if(entity instanceof SweetishFishEntity sweetishFish){
            sweetishFish.setGummyColor(color);
        }
    }
}
