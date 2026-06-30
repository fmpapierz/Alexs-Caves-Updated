package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentHelper;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.MagneticWeaponEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class GalenaGauntletItem extends Item {
    public GalenaGauntletItem(Item.Properties properties) {
        super(properties.stacksTo(1).durability(400).rarity(Rarity.UNCOMMON));
    }

    public InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack itemstack = player.getItemInHand(interactionHand);
        ItemStack otherHand = interactionHand == InteractionHand.MAIN_HAND ? player.getItemInHand(InteractionHand.OFF_HAND) : player.getItemInHand(InteractionHand.MAIN_HAND);
        boolean crystallization = ACEnchantmentHelper.hasEnchantment(level, ACEnchantmentRegistry.CRYSTALLIZATION, itemstack);
        if (otherHand.is(crystallization ? ACTagRegistry.GALENA_GAUNTLET_CRYSTALLIZATION_ITEMS : ACTagRegistry.MAGNETIC_ITEMS)) {
            if (!player.isCreative()) {
                itemstack.hurtAndBreak(1, player, interactionHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            player.startUsingItem(interactionHand);
            return InteractionResult.CONSUME;
        } else {
            return InteractionResult.FAIL;
        }
    }

    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity player, int useTimeLeft) {
        super.releaseUsing(stack, level, player, useTimeLeft);
        if(player instanceof Player realPlayer){
            realPlayer.getCooldowns().addCooldown(stack, 5);

        }
        AlexsCaves.PROXY.clearSoundCacheFor(player);
        player.playSound(ACSoundRegistry.GALENA_GAUNTLET_STOP.get());
        return true;
    }

    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int timeUsing) {
        super.onUseTick(level, living, stack, timeUsing);
        InteractionHand otherHand = InteractionHand.MAIN_HAND;
        if (living.getItemInHand(InteractionHand.OFF_HAND) == stack) {
            otherHand = InteractionHand.MAIN_HAND;
        }
        if (living.getItemInHand(InteractionHand.MAIN_HAND) == stack) {
            otherHand = InteractionHand.OFF_HAND;
        }
        AlexsCaves.PROXY.playWorldSound(living, (byte) 11);
        ItemStack otherStack = living.getItemInHand(otherHand);
        boolean otherMagneticWeaponsInUse = false;
        boolean crystallization = ACEnchantmentHelper.hasEnchantment(level, ACEnchantmentRegistry.CRYSTALLIZATION, stack);
        if (otherStack.is(crystallization ? ACTagRegistry.GALENA_GAUNTLET_CRYSTALLIZATION_ITEMS : ACTagRegistry.MAGNETIC_ITEMS)) {
            for(MagneticWeaponEntity magneticWeapon : level.getEntitiesOfClass(MagneticWeaponEntity.class, living.getBoundingBox().inflate(64, 64, 64))){
                Entity controller = magneticWeapon.getController();
                if(controller != null && controller.is(living)){
                    otherMagneticWeaponsInUse = true;
                    break;
                }
            }
            if(!otherMagneticWeaponsInUse) {
                ItemStack copy = otherStack.copy();
                otherStack.setCount(0);
                MagneticWeaponEntity magneticWeapon = ACEntityRegistry.MAGNETIC_WEAPON.get().create(level, EntitySpawnReason.MOB_SUMMONED);
                magneticWeapon.setItemStack(copy);
                magneticWeapon.setPos(living.position().add(0, 1, 0));
                magneticWeapon.setControllerUUID(living.getUUID());
                level.addFreshEntity(magneticWeapon);
            }
        } else if (!otherStack.isEmpty()) {
            living.stopUsingItem();
        }
    }

    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        // Use-time tracking is client-side cosmetic (the original was guarded by isClientSide()).
    }

    public static void setUseTime(ItemStack stack, int useTime) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt("PrevUseTime", getUseTime(stack));
        tag.putInt("UseTime", useTime);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static int getUseTime(ItemStack stack) {
        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return customData.copyTag().getIntOr("UseTime", 0);
    }

    public static float getLerpedUseTime(ItemStack stack, float f) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        float prev = (float) compoundtag.getIntOr("PrevUseTime", 0);
        float current = (float) compoundtag.getIntOr("UseTime", 0);
        return prev + f * (current - prev);
    }

    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.OFFHAND;
    }

    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return !oldStack.is(ACItemRegistry.GALENA_GAUNTLET.get()) || !newStack.is(ACItemRegistry.GALENA_GAUNTLET.get());
    }
}
