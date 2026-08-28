package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;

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
        if (slot == ArmorType.CHESTPLATE) {
            builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, armorMaterial.getToughness(), AttributeModifier.Operation.ADD_VALUE), slotGroup);
        }
        float knockbackResist = armorMaterial.getKnockbackResistance();
        if (knockbackResist > 0) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, knockbackResist, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        }
        return builder.build();
    }

    /**
     * How much faster the wearer swims than an unequipped entity. 1.20.1 expressed this as a {@code +0.5}
     * modifier on Forge's {@code SWIM_SPEED} attribute, whose base is 1.0 — i.e. a flat 1.5x on the water
     * movement speed. 26.2 has no vanilla attribute for it (WATER_MOVEMENT_EFFICIENCY scales floor-walking,
     * not swim velocity) and NeoForge's own {@code NeoForgeMod.SWIM_SPEED} does not exist on Fabric, so the
     * multiplier is applied by {@code LivingEntityMixin} in {@code :common} instead and both loaders get the
     * identical boost.
     */
    public static float getSwimSpeedMultiplier(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof DivingArmorItem diving
                && diving.armorType == ArmorType.LEGGINGS ? 1.5F : 1.0F;
    }
}
