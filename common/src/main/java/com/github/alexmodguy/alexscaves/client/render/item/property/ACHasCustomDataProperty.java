package com.github.alexmodguy.alexscaves.client.render.item.property;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * {@code alexscaves:has_custom_data} item model condition: true when the stack's {@code minecraft:custom_data}
 * component contains ANY of the listed top-level keys, regardless of value. Vanilla's {@code minecraft:component} /
 * {@code custom_data} condition matches concrete tag VALUES, which cannot express AC's "is a UUID stored?"-style
 * predicates (holocoder {@code BoundEntityUUID}, remote detonator {@code BombPos}/{@code BombDimension},
 * candy cane hook {@code LastLaunchedHookUUID}, totem of possession {@code BoundEntityUUID}) whose values differ
 * per binding. Registered on both loaders through {@link ACItemModelProperties}.
 */
public record ACHasCustomDataProperty(List<String> keys) implements ConditionalItemModelProperty {
    public static final MapCodec<ACHasCustomDataProperty> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("keys").forGetter(ACHasCustomDataProperty::keys)
    ).apply(instance, ACHasCustomDataProperty::new));

    @Override
    public boolean get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext displayContext) {
        CustomData customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (customData.isEmpty()) {
            return false;
        }
        CompoundTag tag = customData.copyTag();
        for (String key : this.keys) {
            if (tag.contains(key)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public MapCodec<ACHasCustomDataProperty> type() {
        return MAP_CODEC;
    }
}
