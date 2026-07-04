package com.github.alexmodguy.alexscaves.server.block.blockentity;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.google.common.collect.ImmutableSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.core.registries.Registries;

import java.util.Set;

public class ACBlockEntityRegistry {

    public static final RegistrationProvider<BlockEntityType<?>> DEF_REG = Registration.create(Registries.BLOCK_ENTITY_TYPE, AlexsCaves.MODID);

    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<VolcanicCoreBlockEntity>> VOLCANIC_CORE = DEF_REG.register("volcanic_core", () -> new BlockEntityType<>(VolcanicCoreBlockEntity::new, Set.of(ACBlockRegistry.VOLCANIC_CORE.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<MagnetBlockEntity>> MAGNET = DEF_REG.register("magnet", () -> new BlockEntityType<>(MagnetBlockEntity::new, Set.of(ACBlockRegistry.SCARLET_MAGNET.get(), ACBlockRegistry.AZURE_MAGNET.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<TeslaBulbBlockEntity>> TESLA_BULB = DEF_REG.register("tesla_bulb", () -> new BlockEntityType<>(TeslaBulbBlockEntity::new, Set.of(ACBlockRegistry.TESLA_BULB.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<HologramProjectorBlockEntity>> HOLOGRAM_PROJECTOR = DEF_REG.register("hologram_projector", () -> new BlockEntityType<>(HologramProjectorBlockEntity::new, Set.of(ACBlockRegistry.HOLOGRAM_PROJECTOR.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<QuarryBlockEntity>> QUARRY = DEF_REG.register("quarry", () -> new BlockEntityType<>(QuarryBlockEntity::new, Set.of(ACBlockRegistry.QUARRY.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<AmbersolBlockEntity>> AMBERSOL = DEF_REG.register("ambersol", () -> new BlockEntityType<>(AmbersolBlockEntity::new, Set.of(ACBlockRegistry.AMBERSOL.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<AmberMonolithBlockEntity>> AMBER_MONOLITH = DEF_REG.register("amber_monolith", () -> new BlockEntityType<>(AmberMonolithBlockEntity::new, Set.of(ACBlockRegistry.AMBER_MONOLITH.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<GeothermalVentBlockEntity>> GEOTHERMAL_VENT = DEF_REG.register("geothermal_vent", () -> new BlockEntityType<>(GeothermalVentBlockEntity::new, Set.of(ACBlockRegistry.GEOTHERMAL_VENT.get(), ACBlockRegistry.GEOTHERMAL_VENT_MEDIUM.get(), ACBlockRegistry.GEOTHERMAL_VENT_THIN.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<NuclearFurnaceBlockEntity>> NUCLEAR_FURNACE = DEF_REG.register("nuclear_furnace", () -> new BlockEntityType<>(NuclearFurnaceBlockEntity::new, Set.of(ACBlockRegistry.NUCLEAR_FURNACE.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<SirenLightBlockEntity>> SIREN_LIGHT = DEF_REG.register("siren_light", () -> new BlockEntityType<>(SirenLightBlockEntity::new, Set.of(ACBlockRegistry.SIREN_LIGHT.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<NuclearSirenBlockEntity>> NUCLEAR_SIREN = DEF_REG.register("nuclear_siren", () -> new BlockEntityType<>(NuclearSirenBlockEntity::new, Set.of(ACBlockRegistry.NUCLEAR_SIREN.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<MetalBarrelBlockEntity>> METAL_BARREL = DEF_REG.register("metal_barrel", () -> new BlockEntityType<>(MetalBarrelBlockEntity::new, Set.of(ACBlockRegistry.METAL_BARREL.get(), ACBlockRegistry.RUSTY_BARREL.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<AbyssalAltarBlockEntity>> ABYSSAL_ALTAR = DEF_REG.register("abyssal_altar", () -> new BlockEntityType<>(AbyssalAltarBlockEntity::new, Set.of(ACBlockRegistry.ABYSSAL_ALTAR.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<CopperValveBlockEntity>> COPPER_VALVE = DEF_REG.register("copper_valve", () -> new BlockEntityType<>(CopperValveBlockEntity::new, Set.of(ACBlockRegistry.COPPER_VALVE.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<EnigmaticEngineBlockEntity>> ENIGMATIC_ENGINE = DEF_REG.register("enigmatic_engine", () -> new BlockEntityType<>(EnigmaticEngineBlockEntity::new, Set.of(ACBlockRegistry.ENIGMATIC_ENGINE.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<BeholderBlockEntity>> BEHOLDER = DEF_REG.register("beholder", () -> new BlockEntityType<>(BeholderBlockEntity::new, Set.of(ACBlockRegistry.BEHOLDER.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<GobthumperBlockEntity>> GOBTHUMPER = DEF_REG.register("gobthumper", () -> new BlockEntityType<>(GobthumperBlockEntity::new, Set.of(ACBlockRegistry.GOBTHUMPER.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<ConversionCrucibleBlockEntity>> CONVERSION_CRUCIBLE = DEF_REG.register("conversion_crucible", () -> new BlockEntityType<>(ConversionCrucibleBlockEntity::new, Set.of(ACBlockRegistry.CONVERSION_CRUCIBLE.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<GingerbarrelBlockEntity>> GINGERBARREL = DEF_REG.register("gingerbarrel", () -> new BlockEntityType<>(GingerbarrelBlockEntity::new, Set.of(ACBlockRegistry.GINGERBARREL.get())));
    public static final RegistryObject<BlockEntityType<?>, BlockEntityType<ConfectionOvenBlockEntity>> CONFECTION_OVEN = DEF_REG.register("confection_oven", () -> new BlockEntityType<>(ConfectionOvenBlockEntity::new, Set.of(ACBlockRegistry.CONFECTION_OVEN.get())));

    // Custom sign blocks are added to vanilla BlockEntityType.SIGN and BlockEntityType.HANGING_SIGN
    // using access transformers to make validBlocks accessible (public-f in accesstransformer.cfg)
    public static void expandVanillaDefinitions() {
        ImmutableSet.Builder<Block> validSignBlocks = new ImmutableSet.Builder<>();
        validSignBlocks.addAll(BlockEntityTypes.SIGN.validBlocks);
        validSignBlocks.add(ACBlockRegistry.PEWEN_SIGN.get());
        validSignBlocks.add(ACBlockRegistry.PEWEN_WALL_SIGN.get());
        validSignBlocks.add(ACBlockRegistry.THORNWOOD_SIGN.get());
        validSignBlocks.add(ACBlockRegistry.THORNWOOD_WALL_SIGN.get());
        BlockEntityTypes.SIGN.validBlocks = validSignBlocks.build();

        ImmutableSet.Builder<Block> validHangingSignBlocks = new ImmutableSet.Builder<>();
        validHangingSignBlocks.addAll(BlockEntityTypes.HANGING_SIGN.validBlocks);
        validHangingSignBlocks.add(ACBlockRegistry.PEWEN_HANGING_SIGN.get());
        validHangingSignBlocks.add(ACBlockRegistry.PEWEN_WALL_HANGING_SIGN.get());
        validHangingSignBlocks.add(ACBlockRegistry.THORNWOOD_HANGING_SIGN.get());
        validHangingSignBlocks.add(ACBlockRegistry.THORNWOOD_WALL_HANGING_SIGN.get());
        BlockEntityTypes.HANGING_SIGN.validBlocks = validHangingSignBlocks.build();
    }
}
