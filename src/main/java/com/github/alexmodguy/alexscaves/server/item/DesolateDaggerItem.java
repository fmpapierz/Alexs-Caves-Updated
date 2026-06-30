package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentHelper;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.DesolateDaggerEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;

public class DesolateDaggerItem extends Item {
    public DesolateDaggerItem(Item.Properties properties) {
        // ToolMaterial.DIAMOND attackDamageBonus is 3.0; baseline 1.0 => total 4 attack damage, -2 attack speed.
        super(properties.sword(ToolMaterial.DIAMOND, 1.0F, -2.0F).durability(360).rarity(ACItemRegistry.getRarityDemonic()));
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity hurt, LivingEntity player) {
        super.postHurtEnemy(stack, hurt, player);
        int delayedLevel = ACEnchantmentHelper.getEnchantmentLevel(player.level(), ACEnchantmentRegistry.IMPENDING_STAB, stack);
        for (int i = 0; i < 1 + ACEnchantmentHelper.getEnchantmentLevel(player.level(), ACEnchantmentRegistry.DOUBLE_STAB, stack); i++) {
            DesolateDaggerEntity daggerEntity = ACEntityRegistry.DESOLATE_DAGGER.get().create(player.level(), EntitySpawnReason.MOB_SUMMONED);
            daggerEntity.setTargetId(hurt.getId());
            daggerEntity.copyPosition(player);
            daggerEntity.setItemStack(stack);
            daggerEntity.orbitFor = (delayedLevel > 0 ? 40 : 20) + player.getRandom().nextInt(10);
            player.level().addFreshEntity(daggerEntity);
        }
    }

    public boolean isValidRepairItem(ItemStack itemStack, ItemStack repairWith) {
        return repairWith.is(ACItemRegistry.PURE_DARKNESS.get());
    }
}
