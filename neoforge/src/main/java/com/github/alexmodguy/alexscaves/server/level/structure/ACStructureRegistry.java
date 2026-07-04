package com.github.alexmodguy.alexscaves.server.level.structure;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class ACStructureRegistry {

    public static final RegistrationProvider<StructureType<?>> DEF_REG = Registration.create(Registries.STRUCTURE_TYPE, AlexsCaves.MODID);

    public static final RegistryObject<StructureType<?>, StructureType<UndergroundCabinStructure>> UNDERGROUND_CABIN = DEF_REG.register("underground_cabin", () -> () -> UndergroundCabinStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<FerrocaveStructure>> FERROCAVE = DEF_REG.register("ferrocave", () -> () -> FerrocaveStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<VolcanoStructure>> VOLCANO = DEF_REG.register("volcano", () -> () -> VolcanoStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<DinoBowlStructure>> DINO_BOWL = DEF_REG.register("dino_bowl", () -> () -> DinoBowlStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<AcidPitStructure>> ACID_PIT = DEF_REG.register("acid_pit", () -> () -> AcidPitStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<OceanTrenchStructure>> OCEAN_TRENCH = DEF_REG.register("ocean_trench", () -> () -> OceanTrenchStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<AbyssalRuinsStructure>> ABYSSAL_RUINS = DEF_REG.register("abyssal_ruins", () -> () -> AbyssalRuinsStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<ForlornCanyonStructure>> FORLORN_CANYON = DEF_REG.register("forlorn_canyon", () -> () -> ForlornCanyonStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<ForlornBridgeStructure>> FORLORN_BRIDGE = DEF_REG.register("forlorn_bridge", () -> () -> ForlornBridgeStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<CakeCaveStructure>> CAKE_CAVE = DEF_REG.register("cake_cave", () -> () -> CakeCaveStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<SodaBottleStructure>> SODA_BOTTLE = DEF_REG.register("soda_bottle", () -> () -> SodaBottleStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<DonutArchStructure>> DONUT_ARCH = DEF_REG.register("donut_arch", () -> () -> DonutArchStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<LicowitchTowerStructure>> LICOWITCH_TOWER = DEF_REG.register("licowitch_tower", () -> () -> LicowitchTowerStructure.CODEC);
    public static final RegistryObject<StructureType<?>, StructureType<GingerbreadTownStructure>> GINGERBREAD_TOWN = DEF_REG.register("gingerbread_town", () -> () -> GingerbreadTownStructure.CODEC);
}
