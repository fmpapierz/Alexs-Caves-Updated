package com.github.alexmodguy.alexscaves.client.render.item.property;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * {@code alexscaves:count_modulo} numeric item model property: {@code (count % modulus) / modulus}. The dinosaur
 * nugget's 1.20.1 {@code nugget} predicate cycled its pile model with the stack count ({@code (count % 4) / 4}),
 * which vanilla's {@code minecraft:count} (raw or normalized, monotone either way) cannot express. Registered on
 * both loaders through {@link ACItemModelProperties}.
 */
public record ACCountModuloProperty(int modulus) implements RangeSelectItemModelProperty {
    public static final MapCodec<ACCountModuloProperty> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("modulus").forGetter(ACCountModuloProperty::modulus)
    ).apply(instance, ACCountModuloProperty::new));

    @Override
    public float get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return (itemStack.getCount() % this.modulus) / (float) this.modulus;
    }

    @Override
    public MapCodec<ACCountModuloProperty> type() {
        return MAP_CODEC;
    }
}
