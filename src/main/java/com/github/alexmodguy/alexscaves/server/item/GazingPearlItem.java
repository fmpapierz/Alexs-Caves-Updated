package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.entity.util.DeepOneReaction;
import com.github.alexmodguy.alexscaves.server.level.storage.ACWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.Locale;
import java.util.function.Consumer;

public class GazingPearlItem extends Item {

    public GazingPearlItem(Item.Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static int getPearlColor(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if(tag.getBooleanOr("HasReputation", false)){
            float shine = (float) (Math.sin(System.currentTimeMillis() / 4000F) + 1F) * 0.5F;
            int reputation = tag.getIntOr("Reputation", 0);
            int color = 100 - reputation;
            int rainbow = Color.HSBtoRGB(color / 200F, shine * 0.3F + 0.7F,  1F);
            return rainbow;
        }else{
            float hue = (System.currentTimeMillis() % 10000) / 10000f;
            float shine = (float) (Math.sin(System.currentTimeMillis() / 4000F) + 1F) * 0.5F;
            int rainbow = Color.HSBtoRGB(hue, shine * 0.3F + 0.7F, 1f);
            return rainbow;
        }
    }


    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if(tag.getBooleanOr("HasReputation", false)){
            int reputation = tag.getIntOr("Reputation", 0);
            DeepOneReaction reaction = DeepOneReaction.fromReputation(reputation);
            String key = "item.alexscaves.gazing_pearl.desc_" + reaction.name().toLowerCase(Locale.ROOT);
            tooltip.accept(Component.translatable(key).withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.ITALIC));
        }
        super.appendHoverText(stack, context, display, tooltip, flagIn);
    }

    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        {
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            long lastReputationTimestamp = tag.getLongOr("LastReputationTimestamp", 0L);
            if(lastReputationTimestamp <= 0 || level.getGameTime() - lastReputationTimestamp > 100){
                ACWorldData acWorldData = ACWorldData.get(level);
                if(acWorldData != null){
                    tag.putLong("LastReputationTimestamp", level.getGameTime());
                    tag.putBoolean("HasReputation", true);
                    tag.putInt("Reputation", acWorldData.getDeepOneReputation(entity.getUUID()));
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                }
            }
        }
    }

    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return !oldStack.is(ACItemRegistry.GAZING_PEARL.get()) || !newStack.is(ACItemRegistry.GAZING_PEARL.get());
    }
}
