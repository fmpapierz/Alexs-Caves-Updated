package com.github.alexmodguy.alexscaves.client.render.item.property;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;

import java.util.function.BiConsumer;

/**
 * The one shared list of AC's custom item model properties (the code half of the data-driven dynamic item models
 * under {@code assets/alexscaves/items/}). NeoForge feeds it {@code RegisterConditionalItemModelPropertyEvent} /
 * {@code RegisterRangeSelectItemModelPropertyEvent} ({@code NeoForgeClientProxy}); Fabric feeds it the two
 * access-widened vanilla {@code ID_MAPPER}s directly from {@code AlexsCavesFabricClient}, exactly like
 * {@code ACItemTintSources}.
 */
public class ACItemModelProperties {

    public static void registerConditional(BiConsumer<Identifier, MapCodec<? extends ConditionalItemModelProperty>> registrar) {
        registrar.accept(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "has_custom_data"), ACHasCustomDataProperty.MAP_CODEC);
    }

    public static void registerRangeSelect(BiConsumer<Identifier, MapCodec<? extends RangeSelectItemModelProperty>> registrar) {
        registrar.accept(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "count_modulo"), ACCountModuloProperty.MAP_CODEC);
        registrar.accept(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "sack_of_sating_state"), ACSackOfSatingStateProperty.MAP_CODEC);
    }
}
