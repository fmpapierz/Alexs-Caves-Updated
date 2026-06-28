package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.google.common.collect.Maps;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Map;

/**
 * Armor material helper class for NeoForge 26.2.
 * In 26.2, ArmorMaterial is a record (net.minecraft.world.item.equipment.ArmorMaterial) bundling
 * durability, defense, repair tag and equipment asset. Items are plain {@link Item}s built via
 * {@code Item.Properties#humanoidArmor(ArmorMaterial, ArmorType)}.
 */
public class ACArmorMaterial {

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, AlexsCaves.MODID);

    public static final ResourceKey<? extends Registry<EquipmentAsset>> EQUIPMENT_ASSET_ROOT = ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("equipment_asset"));

    protected static final int[] MAX_DAMAGE_ARRAY = new int[]{13, 15, 16, 11};

    private final String name;
    private final int durability;
    private final int[] damageReduction;
    private final int enchantability;
    private final Holder<SoundEvent> sound;
    private final float toughness;
    private final TagKey<Item> repairIngredient;
    private final ResourceKey<EquipmentAsset> assetId;
    public float knockbackResistance = 0.0F;
    private Holder<ArmorMaterial> holder;

    public ACArmorMaterial(String name, int durability, int[] damageReduction, int enchantability, Holder<SoundEvent> sound, float toughness) {
        this(name, durability, damageReduction, enchantability, sound, toughness, 0F);
    }

    public ACArmorMaterial(String name, int durability, int[] damageReduction, int enchantability, Holder<SoundEvent> sound, float toughness, float knockbackResist) {
        this.name = name;
        this.durability = durability;
        this.damageReduction = damageReduction;
        this.enchantability = enchantability;
        this.sound = sound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResist;
        this.repairIngredient = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "repairs_" + name + "_armor"));
        this.assetId = ResourceKey.create(EQUIPMENT_ASSET_ROOT, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name));
        registerMaterial();
    }

    private void registerMaterial() {
        this.holder = ARMOR_MATERIALS.register(this.name, () -> {
            Map<ArmorType, Integer> defenseMap = Maps.newEnumMap(Map.of(
                    ArmorType.BOOTS, this.damageReduction[3],
                    ArmorType.LEGGINGS, this.damageReduction[2],
                    ArmorType.CHESTPLATE, this.damageReduction[1],
                    ArmorType.HELMET, this.damageReduction[0],
                    ArmorType.BODY, this.damageReduction[1]
            ));
            return new ArmorMaterial(
                    this.durability,
                    defenseMap,
                    this.enchantability,
                    this.sound,
                    this.toughness,
                    this.knockbackResistance,
                    this.repairIngredient,
                    this.assetId
            );
        });
    }

    public int getDurabilityForType(ArmorType type) {
        return MAX_DAMAGE_ARRAY[type.ordinal()] * this.durability;
    }

    public int getDefenseForType(ArmorType type) {
        return this.damageReduction[type.ordinal()];
    }

    public int getEnchantmentValue() {
        return this.enchantability;
    }

    public Holder<SoundEvent> getEquipSound() {
        return this.sound;
    }

    public TagKey<Item> getRepairIngredient() {
        return this.repairIngredient;
    }

    public ResourceKey<EquipmentAsset> getAssetId() {
        return this.assetId;
    }

    public String getName() {
        return name;
    }

    public float getToughness() {
        return toughness;
    }

    public float getKnockbackResistance() {
        return knockbackResistance;
    }

    public Holder<ArmorMaterial> getHolder() {
        return holder;
    }
}
