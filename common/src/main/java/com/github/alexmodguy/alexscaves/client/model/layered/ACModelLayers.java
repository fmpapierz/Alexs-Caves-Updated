package com.github.alexmodguy.alexscaves.client.model.layered;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * AC's custom armor {@link ModelLayerLocation}s. The constants are loader-agnostic and are read by the armor
 * models/renderers in {@code :common}. Registration of the {@link LayerDefinition}s is loader-specific, so it is
 * exposed through {@link #registerAll(BiConsumer)}: NeoForge adapts it to
 * {@code EntityRenderersEvent.RegisterLayerDefinitions#registerLayerDefinition}, Fabric to
 * {@code EntityModelLayerRegistry#registerModelLayer}.
 */
public class ACModelLayers {

    public static final ModelLayerLocation PRIMORDIAL_ARMOR = createLocation("primordial_armor", "main");
    public static final ModelLayerLocation HAZMAT_ARMOR = createLocation("hazmat_armor", "main");
    public static final ModelLayerLocation DIVING_ARMOR = createLocation("diving_armor", "main");
    public static final ModelLayerLocation DARKNESS_ARMOR = createLocation("darkness_armor", "main");
    public static final ModelLayerLocation RAINBOUNCE_ARMOR = createLocation("rainbounce_armor", "main");
    public static final ModelLayerLocation GINGERBREAD_ARMOR = createLocation("gingerbread_armor", "main");

    public static void registerAll(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> registrar) {
        registrar.accept(PRIMORDIAL_ARMOR, () -> PrimordialArmorModel.createArmorLayer(new CubeDeformation(0.5F)));
        registrar.accept(HAZMAT_ARMOR, () -> HazmatArmorModel.createArmorLayer(new CubeDeformation(0.5F)));
        registrar.accept(DIVING_ARMOR, () -> DivingArmorModel.createArmorLayer(new CubeDeformation(0.5F)));
        registrar.accept(DARKNESS_ARMOR, () -> DarknessArmorModel.createArmorLayer(new CubeDeformation(0.5F)));
        registrar.accept(RAINBOUNCE_ARMOR, () -> RainbounceArmorModel.createArmorLayer(new CubeDeformation(0.75F)));
        registrar.accept(GINGERBREAD_ARMOR, () -> GingerbreadArmorModel.createArmorLayer(new CubeDeformation(0.5F)));
    }

    private static ModelLayerLocation createLocation(String model, String layer) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, model), layer);
    }
}
