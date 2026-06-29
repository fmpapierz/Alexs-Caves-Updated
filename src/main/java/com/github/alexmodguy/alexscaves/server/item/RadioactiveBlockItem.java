package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.message.UpdateEffectVisualityEntityMessage;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexthe666.citadel.item.BlockItemWithSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;

public class RadioactiveBlockItem extends BlockItemWithSupplier {

    private final float randomChanceOfRadiation;

    public RadioactiveBlockItem(DeferredHolder<Block, Block> blockSupplier, Properties props, float randomChanceOfRadiation) {
        super(blockSupplier, props);
        this.randomChanceOfRadiation = randomChanceOfRadiation;
    }

    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (entity instanceof LivingEntity living && !(living instanceof Player player && player.isCreative())) {
            float stackChance = stack.getCount() * randomChanceOfRadiation;
            float hazmatMultiplier = 1F - HazmatArmorItem.getWornAmount(living) / 4F;
            if (!living.hasEffect(ACEffectRegistry.IRRADIATED) && level.getRandom().nextFloat() < stackChance * hazmatMultiplier) {
                MobEffectInstance instance = new MobEffectInstance(ACEffectRegistry.IRRADIATED, 1800);
                living.addEffect(instance);
                AlexsCaves.sendMSGToAll(new UpdateEffectVisualityEntityMessage(entity.getId(), entity.getId(), 0, instance.getDuration()));
            }
        }
    }


}
