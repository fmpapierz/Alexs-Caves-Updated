package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.common.NeoForgeMod;

public class DivingArmorItem extends Item {
    private final ACArmorMaterial acMaterial;
    private final ArmorType armorType;

    public DivingArmorItem(Item.Properties properties, ACArmorMaterial armorMaterial, ArmorType slot) {
        super(properties
                .humanoidArmor(armorMaterial.getHolder().value(), slot)
                .durability(armorMaterial.getDurabilityForType(slot))
                .attributes(createDivingAttributes(armorMaterial, slot)));
        this.acMaterial = armorMaterial;
        this.armorType = slot;
    }

    private static ItemAttributeModifiers createDivingAttributes(ACArmorMaterial armorMaterial, ArmorType slot) {
        Identifier id = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "armor_diving_" + slot.getName());
        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(slot.getSlot());
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        builder.add(Attributes.ARMOR, new AttributeModifier(id, armorMaterial.getDefenseForType(slot), AttributeModifier.Operation.ADD_VALUE), slotGroup);
        if (slot == ArmorType.LEGGINGS) {
            builder.add(NeoForgeMod.SWIM_SPEED, new AttributeModifier(id, 0.5D, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        } else if (slot == ArmorType.CHESTPLATE) {
            builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, armorMaterial.getToughness(), AttributeModifier.Operation.ADD_VALUE), slotGroup);
        }
        float knockbackResist = armorMaterial.getKnockbackResistance();
        if (knockbackResist > 0) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, knockbackResist, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        }
        return builder.build();
    }
}
