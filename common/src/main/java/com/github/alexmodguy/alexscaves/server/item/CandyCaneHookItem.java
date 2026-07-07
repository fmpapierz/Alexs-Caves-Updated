package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.entity.item.CandyCaneHookEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.GumWormSegmentEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

import javax.annotation.Nullable;
import java.util.UUID;

public class CandyCaneHookItem extends Item {

    public CandyCaneHookItem(Item.Properties properties) {
        super(properties.durability(200));
    }

    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        ItemStack itemStackOpposite = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if(!level.isClientSide()){
            if (canLaunchHook(player, itemstack, level, true, hand) && (hand == InteractionHand.MAIN_HAND || !itemStackOpposite.is(this) || isHookLaunchedInWorld(level, itemStackOpposite))) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), ACSoundRegistry.CANDY_CANE_HOOK_LAUNCH.get(), SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
                CandyCaneHookEntity hookEntity = new CandyCaneHookEntity(player, level, itemstack, hand == InteractionHand.OFF_HAND);
                hookEntity.setOwner(player);
                hookEntity.setReeling(false);
                if (!level.isClientSide()) {
                    level.addFreshEntity(hookEntity);
                }
                setLastLaunchedHookUUID(itemstack, hookEntity.getUUID());
                setReelingIn(itemstack, false);

                player.awardStat(Stats.ITEM_USED.get(this));
                player.gameEvent(GameEvent.ITEM_INTERACT_START);
                player.swing(hand);
                return InteractionResult.CONSUME;
            } else if(!(player.getRootVehicle() instanceof GumWormSegmentEntity) && !(itemStackOpposite.is(this) && !isActive(itemStackOpposite))){
                if (isActive(itemstack)) {
                    InteractionHand oppositeHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                    if(itemStackOpposite.is(this) && isActive(itemStackOpposite) && !isReelingIn(itemStackOpposite)){
                        setReelingIn(itemStackOpposite, true);
                        if (!level.isClientSide()) {
                            itemStackOpposite.hurtAndBreak(1, player, oppositeHand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                        }
                    }
                    if (!isReelingIn(itemstack)) {
                        setReelingIn(itemstack, true);
                        if (!level.isClientSide()) {
                            itemstack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                        }
                        level.playSound(null, player.getX(), player.getY(), player.getZ(), ACSoundRegistry.CANDY_CANE_HOOK_REEL.get(), SoundSource.NEUTRAL, 1.0F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
                        player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }
        return InteractionResult.PASS;
    }

    private boolean isHookLaunchedInWorld(Level level, ItemStack stack) {
        if(isActive(stack)){
            CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
            CompoundTag compoundTag = customData.copyTag();
            if (level instanceof ServerLevel serverLevel && compoundTag.contains("LastLaunchedHookUUID")) {
                UUID hookUUID = compoundTag.read("LastLaunchedHookUUID", UUIDUtil.CODEC).orElse(null);
                Entity entity = hookUUID == null ? null : serverLevel.getEntity(hookUUID);
                if (entity instanceof CandyCaneHookEntity candyCaneHook) {
                    return candyCaneHook.isAlive() && candyCaneHook.tickCount > 0;
                }
            }
        }
        return false;
    }

    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);

        if (entity instanceof Player player && !(stack == player.getItemBySlot(EquipmentSlot.MAINHAND) || stack == player.getItemBySlot(EquipmentSlot.OFFHAND)) && isActive(stack)) {
            if (!isReelingIn(stack)) {
                setReelingIn(stack, true);
            }
            if (canLaunchHook(player, stack, level, false, InteractionHand.MAIN_HAND)) {
                setLastLaunchedHookUUID(stack, null);
            }
        }
    }

    public static boolean isActive(ItemStack itemStack) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag compoundtag = customData.copyTag();
        return compoundtag.contains("LastLaunchedHookUUID");
    }

    @Nullable
    public static UUID getLaunchedHookUUID(ItemStack itemStack) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag compoundtag = customData.copyTag();
        return compoundtag.read("LastLaunchedHookUUID", UUIDUtil.CODEC).orElse(null);
    }

    public static void setLastLaunchedHookUUID(ItemStack itemStack, @Nullable UUID uuid) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag compoundtag = customData.copyTag();
        if(uuid == null){
            compoundtag.remove("LastLaunchedHookUUID");
        }else{
            compoundtag.store("LastLaunchedHookUUID", UUIDUtil.CODEC, uuid);
        }
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
    }


    public static boolean isReelingIn(ItemStack itemStack) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag compoundtag = customData.copyTag();
        return isActive(itemStack) && compoundtag.getBooleanOr("Reeling", false);
    }

    public static void setReelingIn(ItemStack itemStack, boolean reeling) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag compoundtag = customData.copyTag();
        compoundtag.putBoolean("Reeling", reeling);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
    }

    public static boolean canLaunchHook(Player player, ItemStack itemStack, Level level, boolean checkHands, InteractionHand hand) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag compoundtag = customData.copyTag();
        if (level instanceof ServerLevel serverLevel && compoundtag.contains("LastLaunchedHookUUID")) {
            UUID hookUUID = compoundtag.read("LastLaunchedHookUUID", UUIDUtil.CODEC).orElse(null);
            Entity entity = hookUUID == null ? null : serverLevel.getEntity(hookUUID);
            if (entity instanceof CandyCaneHookEntity candyCaneHook) {
                return !(candyCaneHook.isAlive() && candyCaneHook.getOwner() != null && candyCaneHook.getOwner().is(player) && (!checkHands || hand == candyCaneHook.getHandLaunchedFrom()));
            }
            return true;
        } else {
            return true;
        }
    }

    // TODO(fabric): the NeoForge extension-point override Item#canPerformAction(ItemInstance, ItemAbility)
    // advertised FISHING_ROD_CAST for this item. That override is a loader-specific extension method with no
    // vanilla supertype in :common (see IItemAbilityService javadoc: such overrides "stay loader-specific"),
    // so it is re-added per-loader (NeoForge: subclass/mixin; Fabric: mixin) rather than living here.
}
