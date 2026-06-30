package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.message.ArmorKeyMessage;
import com.github.alexmodguy.alexscaves.server.message.UpdateItemTagMessage;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.equipment.ArmorType;

import javax.annotation.Nullable;

public class DarknessArmorItem extends Item implements CustomArmorPostRender, KeybindUsingArmor, UpdatesStackTags {

    private final ACArmorMaterial acMaterial;
    private final ArmorType armorType;

    public DarknessArmorItem(Item.Properties properties, ACArmorMaterial armorMaterial, ArmorType slot) {
        super(properties
                .humanoidArmor(armorMaterial.getHolder().value(), slot)
                .durability(armorMaterial.getDurabilityForType(slot))
                .rarity(ACItemRegistry.getRarityDemonic()));
        this.acMaterial = armorMaterial;
        this.armorType = slot;
    }

    private static boolean canChargeUp(LivingEntity entity, boolean creative) {
        return (!DarknessIncarnateEffect.isInLight(entity, 11) || creative && entity instanceof Player player && player.isCreative()) && entity.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.HOOD_OF_DARKNESS.get()) && !entity.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE);
    }

    public static boolean canChargeUp(ItemStack itemStack) {
        CustomData customData = itemStack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return true;
        }
        CompoundTag tag = customData.copyTag();
        return tag.getBooleanOr("CanCharge", false);
    }

    public static boolean hasMeter(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(ACItemRegistry.CLOAK_OF_DARKNESS.get()) && player.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.HOOD_OF_DARKNESS.get()) && !player.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE);
    }

    public static float getMeterProgress(ItemStack cloak) {
        CustomData customData = cloak.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return 0.0F;
        }
        CompoundTag tag = customData.copyTag();
        return tag.getIntOr("CloakCharge", 0) / (float) AlexsCaves.COMMON_CONFIG.darknessCloakChargeTime.get();
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (stack.is(ACItemRegistry.CLOAK_OF_DARKNESS.get()) && entity instanceof LivingEntity living) {
            // Handle charging when worn on chest
            if (living.getItemBySlot(EquipmentSlot.CHEST) == stack && entity instanceof Player player) {
                CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
                CompoundTag tag = customData.copyTag();
                int charge = tag.getIntOr("CloakCharge", 0);
                boolean flag = false;
                if (charge < AlexsCaves.COMMON_CONFIG.darknessCloakChargeTime.get() && canChargeUp(stack)) {
                    charge += 1;
                    tag.putInt("CloakCharge", charge);
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                    flag = true;
                }
                if (flag) {
                    AlexsCaves.sendNonLocal(new UpdateItemTagMessage(player.getId(), stack), (ServerPlayer) player);
                }
            }
            if (living.getItemBySlot(EquipmentSlot.CHEST) == stack) {
                CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
                CompoundTag tag = customData.copyTag();
                long lastLightTimestamp = tag.getLongOr("LastLightTimestamp", 0L);
                long lastEquipMessageTime = tag.getLongOr("LastEquipMessageTime", 0L);
                boolean modified = false;
                if (lastLightTimestamp <= 0 || level.getGameTime() - lastLightTimestamp > 10) {
                    tag.putLong("LastLightTimestamp", level.getGameTime());
                    tag.putBoolean("CanCharge", canChargeUp(living, true));
                    modified = true;
                }
                if (lastEquipMessageTime <= 0 && entity instanceof ServerPlayer player) {
                    tag.putLong("LastEquipMessageTime", level.getGameTime());
                    player.sendSystemMessage(Component.translatable("item.alexscaves.cloak_of_darkness.equip"), true);
                    modified = true;
                }
                if (modified) {
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                }
            }
        }
    }

    public void onKeyPacket(Entity wearer, ItemStack itemStack, int key) {
        if (wearer instanceof LivingEntity living && canChargeUp(living, false)) {
            CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
            CompoundTag tag = customData.copyTag();
            tag.putInt("CloakCharge", 0);
            itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            living.addEffect(new MobEffectInstance(ACEffectRegistry.DARKNESS_INCARNATE, AlexsCaves.COMMON_CONFIG.darknessCloakFlightTime.get(), 0, false, false, false));
        } else if (wearer instanceof ServerPlayer player && !wearer.level().isClientSide()) {
            player.sendSystemMessage(Component.translatable("item.alexscaves.cloak_of_darkness.requires_darkness"), true);
        }
    }
}
