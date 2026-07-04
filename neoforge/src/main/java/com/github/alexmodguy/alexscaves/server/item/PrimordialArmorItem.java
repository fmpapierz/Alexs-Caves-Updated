package com.github.alexmodguy.alexscaves.server.item;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;

public class PrimordialArmorItem extends Item {

    private final ACArmorMaterial acMaterial;
    private final ArmorType armorType;

    public PrimordialArmorItem(Item.Properties properties, ACArmorMaterial armorMaterial, ArmorType slot) {
        super(properties.humanoidArmor(armorMaterial.getHolder().value(), slot).durability(armorMaterial.getDurabilityForType(slot)));
        this.acMaterial = armorMaterial;
        this.armorType = slot;
    }

    public static int getExtraSaturationFromArmor(LivingEntity entity) {
        int i = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.PRIMORDIAL_HELMET.get())) {
            i++;
        }
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ACItemRegistry.PRIMORDIAL_TUNIC.get())) {
            i++;
        }
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ACItemRegistry.PRIMORDIAL_PANTS.get())) {
            i++;
        }
        return i;
    }
}
