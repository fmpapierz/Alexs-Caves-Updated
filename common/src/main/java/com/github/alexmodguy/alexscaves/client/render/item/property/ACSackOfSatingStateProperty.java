package com.github.alexmodguy.alexscaves.client.render.item.property;

import com.github.alexmodguy.alexscaves.server.item.SackOfSatingItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * {@code alexscaves:sack_of_sating_state} numeric item model property, the 1.20.1 {@code open} predicate verbatim:
 * 1.0 while the sack is chewing (within 30 ticks of {@code ChewTimestamp}, read against the level's game time),
 * 0.5 when the sack is mouth-open — no stored data yet, or the holding player is dragging food over it in a menu —
 * and 0.0 (mouth shut) otherwise. Reads the game time and the carried menu stack, so it can only ever be a
 * code-registered property; registered on both loaders through {@link ACItemModelProperties}.
 */
public record ACSackOfSatingStateProperty() implements RangeSelectItemModelProperty {
    public static final MapCodec<ACSackOfSatingStateProperty> MAP_CODEC = MapCodec.unit(new ACSackOfSatingStateProperty());

    @Override
    public float get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        if (level != null && SackOfSatingItem.isChewing(itemStack, level.getGameTime())) {
            return 1.0F;
        }
        boolean noStoredData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty();
        LivingEntity living = owner == null ? null : owner.asLivingEntity();
        if (noStoredData || living instanceof Player player && player.containerMenu != null
                && SackOfSatingItem.calculateWholeStackHungerValue(player.containerMenu.getCarried(), player) > 0) {
            return 0.5F;
        }
        return 0.0F;
    }

    @Override
    public MapCodec<ACSackOfSatingStateProperty> type() {
        return MAP_CODEC;
    }
}
