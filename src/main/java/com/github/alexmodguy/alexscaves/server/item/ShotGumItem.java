package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentHelper;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.GumballEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import java.util.function.Predicate;

public class ShotGumItem extends Item implements UpdatesStackTags, AlwaysCombinableOnAnvil {

    public static final Predicate<ItemStack> AMMO = (stack) -> {
        return stack.getItem() == ACItemRegistry.GUMBALL_PILE.get().asItem();
    };
    public static final int MAX_AMMO = 4;

    public ShotGumItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return !oldStack.is(ACItemRegistry.SHOT_GUM.get()) || !newStack.is(ACItemRegistry.SHOT_GUM.get());
    }

    public static float getLerpedShootTime(ItemStack stack, float f) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        float prev = (float) compoundtag.getIntOr("PrevShootTime", 0);
        float current = (float) compoundtag.getIntOr("ShootTime", 0);
        return prev + f * (current - prev);
    }

    public static float getLerpedCrankAngle(ItemStack stack, float f) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        float prev = compoundtag.getFloatOr("PrevCrankAngle", 0F);
        float current = compoundtag.getFloatOr("CrankAngle", 0F);
        return prev + f * (current - prev);
    }

    public static int getShootTime(ItemStack stack) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return compoundtag.getIntOr("ShootTime", 0);
    }

    public static void setShootTime(ItemStack stack, int i) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        compoundtag.putInt("ShootTime", i);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
    }

    public static float getCrankAngle(ItemStack stack) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return compoundtag.getFloatOr("CrankAngle", 0F);
    }

    public static void setCrankAngle(ItemStack stack, float angle) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        compoundtag.putFloat("CrankAngle", angle);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
    }

    public static int getGumballsLeft(ItemStack stack) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return compoundtag.contains("Gumballs") ? compoundtag.getIntOr("Gumballs", MAX_AMMO) : MAX_AMMO;
    }

    public static void setGumballsLeft(ItemStack stack, int i) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        compoundtag.putInt("Gumballs", i);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
    }

    public static boolean isShooting(ItemStack stack) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return compoundtag.getBooleanOr("Shooting", false);
    }

    public static void setShooting(ItemStack stack, boolean shooting) {
        CompoundTag compoundtag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        compoundtag.putBoolean("Shooting", shooting);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
    }

    public static boolean hasAmmo(ItemStack stack) {
        return getGumballsLeft(stack) > 0;
    }

    public InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack itemstack = player.getItemInHand(interactionHand);
        if (hasAmmo(itemstack)) {
            if(getShootTime(itemstack) == 0 && !isShooting(itemstack)){
                setShooting(itemstack, true);
            }
            return InteractionResult.PASS;
        } else {
            ItemStack ammo = findAmmo(player);
            boolean flag = player.isCreative();
            if (!ammo.isEmpty()) {
                ammo.shrink(1);
                flag = true;
            }
            if (flag) {
                setGumballsLeft(itemstack, MAX_AMMO);
                player.level().playSound((Player) null, player.getX(), player.getY(), player.getZ(), ACSoundRegistry.SHOTGUM_RELOAD.get(), player.getSoundSource(), 1.0F, 1.0F);
            } else {
                player.level().playSound((Player) null, player.getX(), player.getY(), player.getZ(), ACSoundRegistry.SHOTGUM_EMPTY.get(), player.getSoundSource(), 1.0F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        boolean shooting = isShooting(stack);
        int shootTime = getShootTime(stack);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        boolean tagModified = false;
        if (tag.getIntOr("PrevShootTime", 0) != tag.getIntOr("ShootTime", 0)) {
            tag.putInt("PrevShootTime", getShootTime(stack));
            tagModified = true;
        }
        if (tag.getFloatOr("PrevCrankAngle", 0F) != tag.getFloatOr("CrankAngle", 0F)) {
            tag.putFloat("PrevCrankAngle", getCrankAngle(stack));
            tagModified = true;
        }
        if (tagModified) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }

        if(shootTime == 5 && shooting){
            level.playSound((Player) null, entity.getX(), entity.getY(), entity.getZ(), ACSoundRegistry.SHOTGUM_SHOOT.get(), entity.getSoundSource(), 1.0F, 1.0F);
            setShooting(stack, false);
            boolean leftHand = false;
            boolean ricochetEnchant = ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.TARGETED_RICOCHET, stack) > 0;
            boolean splitEnchant = ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.TRIPLE_SPLIT, stack) > 0;
            boolean explosiveEnchant = ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.EXPLOSIVE_FLAVOR, stack) > 0;
            int maximumBounces = 4 + ACEnchantmentHelper.getEnchantmentLevel(level, ACEnchantmentRegistry.BOUNCY_BALL, stack) * 2;
            if(entity instanceof LivingEntity living){
                boolean mainHand = living.getItemInHand(InteractionHand.MAIN_HAND) == stack;
                boolean offHand = living.getItemInHand(InteractionHand.OFF_HAND) == stack;
                leftHand = mainHand && living.getMainArm() == HumanoidArm.LEFT || offHand && living.getMainArm() == HumanoidArm.RIGHT;
                for(int gumballs = 0; gumballs < (explosiveEnchant ? 1 : 2); gumballs++){
                    GumballEntity gumballEntity = new GumballEntity(level, living);
                    Vec3 relativePos = new Vec3((explosiveEnchant ? 0.0F : (gumballs < 1 ? 0.15F : -0.15F)) + (leftHand ? 0.35F : -0.35F), 0, 0.75F).xRot(-entity.getXRot() * ((float) Math.PI / 180F)).yRot(-entity.getYHeadRot() * ((float) Math.PI / 180F));
                    Vec3 gumballPos = entity.position().add(0, entity.getBbHeight() * 0.8F, 0).add(relativePos);
                    gumballEntity.setPos(gumballPos);
                    gumballEntity.setTargetsOnBounce(ricochetEnchant);
                    gumballEntity.setSplitsOnHit(splitEnchant);
                    gumballEntity.setExplosive(explosiveEnchant);
                    gumballEntity.shootFromRotation(entity, entity.getXRot(), entity.getYRot(), 0.0F, explosiveEnchant ? 0.5F : 1.5F, 5.0F);
                    gumballEntity.setMaximumBounces(maximumBounces);
                    gumballEntity.setDamage(4.0F);
                    if(!level.isClientSide()){
                        level.addFreshEntity(gumballEntity);
                    }
                }
            }
            if(!(entity instanceof Player player && player.isCreative())){
                setGumballsLeft(stack, Math.max(getGumballsLeft(stack) - 1, 0));
            }
        }
        if (shooting && shootTime < 5) {
            setShootTime(stack, shootTime + 1);
        }
        if (!shooting && shootTime > 0) {
            setShootTime(stack, shootTime - 1);
        }
        if(shooting){
            setCrankAngle(stack, getCrankAngle(stack) + 45);
        }
    }

    public static boolean shouldBeHeldUpright(ItemStack itemStack) {
        return hasAmmo(itemStack);
    }

    private ItemStack findAmmo(Player entity) {
        if (entity.isCreative()) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < entity.getInventory().getContainerSize(); ++i) {
            ItemStack itemstack1 = entity.getInventory().getItem(i);
            if (AMMO.test(itemstack1)) {
                return itemstack1;
            }
        }
        return ItemStack.EMPTY;
    }


    public boolean isBarVisible(ItemStack stack) {
        return getGumballsLeft(stack) != MAX_AMMO;
    }

    public int getBarWidth(ItemStack stack) {
        return Math.round((float) getGumballsLeft(stack) * 13.0F / (float) MAX_AMMO);
    }

    public int getBarColor(ItemStack stack) {
        return 0XFF9FFF;
    }
}
