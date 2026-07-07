package com.github.alexmodguy.alexscaves.server.entity;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.*;
import com.github.alexmodguy.alexscaves.server.entity.living.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

public class ACEntityRegistry {


    public static final RegistrationProvider<EntityType<?>> DEF_REG = Registration.create(Registries.ENTITY_TYPE, AlexsCaves.MODID);

    /** Loader-agnostic spawn-placement sink (NeoForge RegisterSpawnPlacementsEvent / Fabric SpawnPlacements). */
    
    public interface SpawnPlacementRegister {
        <T extends net.minecraft.world.entity.Entity> void register(EntityType<T> type, net.minecraft.world.entity.SpawnPlacementType placementType, net.minecraft.world.level.levelgen.Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate);
    }
    // Custom MobCategory values registered via enum extension in enumextensions.json
    // These preserve the 1.20 spawn behavior with custom spawn limits
    private static ResourceKey<EntityType<?>> acEntityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name));
    }

    public static final MobCategory CAVE_CREATURE = MobCategory.valueOf("ALEXSCAVES_CAVE_CREATURE");
    public static final MobCategory DEEP_SEA_CREATURE = MobCategory.valueOf("ALEXSCAVES_DEEP_SEA_CREATURE");
    public static final RegistryObject<EntityType<?>, EntityType<AlexsCavesBoatEntity>> BOAT = DEF_REG.register("boat", () -> (EntityType) EntityType.Builder.of(AlexsCavesBoatEntity::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build(acEntityKey("ac_boat")));
    public static final RegistryObject<EntityType<?>, EntityType<AlexsCavesChestBoatEntity>> CHEST_BOAT = DEF_REG.register("chest_boat", () -> (EntityType) EntityType.Builder.of(AlexsCavesChestBoatEntity::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build(acEntityKey("ac_chest_boat")));
    public static final RegistryObject<EntityType<?>, EntityType<MovingMetalBlockEntity>> MOVING_METAL_BLOCK = DEF_REG.register("moving_metal_block", () -> (EntityType) EntityType.Builder.of(MovingMetalBlockEntity::new, MobCategory.MISC).sized(0.99F, 0.99F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("moving_metal_block")));
    public static final RegistryObject<EntityType<?>, EntityType<TeletorEntity>> TELETOR = DEF_REG.register("teletor", () -> (EntityType) EntityType.Builder.of(TeletorEntity::new, MobCategory.MONSTER).sized(0.99F, 1.99F).build(acEntityKey("teletor")));
    public static final RegistryObject<EntityType<?>, EntityType<MagneticWeaponEntity>> MAGNETIC_WEAPON = DEF_REG.register("magnetic_weapon", () -> (EntityType) EntityType.Builder.of(MagneticWeaponEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).clientTrackingRange(20).build(acEntityKey("magnetic_weapon")));
    public static final RegistryObject<EntityType<?>, EntityType<MagnetronEntity>> MAGNETRON = DEF_REG.register("magnetron", () -> (EntityType) EntityType.Builder.of(MagnetronEntity::new, MobCategory.MONSTER).sized(0.8F, 2.0F).build(acEntityKey("magnetron")));
    public static final RegistryObject<EntityType<?>, EntityType<BoundroidEntity>> BOUNDROID = DEF_REG.register("boundroid", () -> (EntityType) EntityType.Builder.of(BoundroidEntity::new, MobCategory.MONSTER).sized(1.4F, 0.75F).build(acEntityKey("boundroid")));
    public static final RegistryObject<EntityType<?>, EntityType<BoundroidWinchEntity>> BOUNDROID_WINCH = DEF_REG.register("boundroid_winch", () -> (EntityType) EntityType.Builder.of(BoundroidWinchEntity::new, MobCategory.MONSTER).sized(0.8F, 1.4F).build(acEntityKey("boundroid_winch")));
    public static final RegistryObject<EntityType<?>, EntityType<FerrouslimeEntity>> FERROUSLIME = DEF_REG.register("ferrouslime", () -> (EntityType) EntityType.Builder.of(FerrouslimeEntity::new, MobCategory.MONSTER).sized(0.85F, 0.85F).build(acEntityKey("ferrouslime")));
    public static final RegistryObject<EntityType<?>, EntityType<NotorEntity>> NOTOR = DEF_REG.register("notor", () -> (EntityType) EntityType.Builder.of(NotorEntity::new, MobCategory.AMBIENT).sized(0.5F, 0.65F).build(acEntityKey("notor")));
    public static final RegistryObject<EntityType<?>, EntityType<QuarrySmasherEntity>> QUARRY_SMASHER = DEF_REG.register("quarry_smasher", () -> (EntityType) EntityType.Builder.of(QuarrySmasherEntity::new, MobCategory.MISC).sized(0.9F, 1.2F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("quarry_smasher")));
    public static final RegistryObject<EntityType<?>, EntityType<SeekingArrowEntity>> SEEKING_ARROW = DEF_REG.register("seeking_arrow", () -> (EntityType) EntityType.Builder.of(SeekingArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("seeking_arrow")));
    public static final RegistryObject<EntityType<?>, EntityType<SubterranodonEntity>> SUBTERRANODON = DEF_REG.register("subterranodon", () -> (EntityType) EntityType.Builder.of(SubterranodonEntity::new, CAVE_CREATURE).sized(1.75F, 1.2F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("subterranodon")));
    public static final RegistryObject<EntityType<?>, EntityType<VallumraptorEntity>> VALLUMRAPTOR = DEF_REG.register("vallumraptor", () -> (EntityType) EntityType.Builder.of(VallumraptorEntity::new, CAVE_CREATURE).sized(0.8F, 1.5F).setTrackingRange(8).build(acEntityKey("vallumraptor")));
    public static final RegistryObject<EntityType<?>, EntityType<GrottoceratopsEntity>> GROTTOCERATOPS = DEF_REG.register("grottoceratops", () -> (EntityType) EntityType.Builder.of(GrottoceratopsEntity::new, CAVE_CREATURE).sized(2.3F, 2.5F).setTrackingRange(8).build(acEntityKey("grottoceratops")));
    public static final RegistryObject<EntityType<?>, EntityType<TrilocarisEntity>> TRILOCARIS = DEF_REG.register("trilocaris", () -> (EntityType) EntityType.Builder.of(TrilocarisEntity::new, MobCategory.WATER_AMBIENT).sized(0.9F, 0.4F).build(acEntityKey("trilocaris")));
    public static final RegistryObject<EntityType<?>, EntityType<TremorsaurusEntity>> TREMORSAURUS = DEF_REG.register("tremorsaurus", () -> (EntityType) EntityType.Builder.of(TremorsaurusEntity::new, CAVE_CREATURE).sized(2.5F, 3.85F).setTrackingRange(8).build(acEntityKey("tremorsaurus")));
    public static final RegistryObject<EntityType<?>, EntityType<RelicheirusEntity>> RELICHEIRUS = DEF_REG.register("relicheirus", () -> (EntityType) EntityType.Builder.of(RelicheirusEntity::new, CAVE_CREATURE).sized(2.65F, 5.9F).setTrackingRange(9).build(acEntityKey("relicheirus")));
    public static final RegistryObject<EntityType<?>, EntityType<LuxtructosaurusEntity>> LUXTRUCTOSAURUS = DEF_REG.register("luxtructosaurus", () -> (EntityType) EntityType.Builder.of(LuxtructosaurusEntity::new, MobCategory.MONSTER).sized(6.0F, 8.5F).setTrackingRange(12).fireImmune().build(acEntityKey("luxtructosaurus")));
    public static final RegistryObject<EntityType<?>, EntityType<TephraEntity>> TEPHRA = DEF_REG.register("tephra", () -> (EntityType) EntityType.Builder.of(TephraEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).fireImmune().setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("tephra")));
    public static final RegistryObject<EntityType<?>, EntityType<AtlatitanEntity>> ATLATITAN = DEF_REG.register("atlatitan", () -> (EntityType) EntityType.Builder.of(AtlatitanEntity::new, CAVE_CREATURE).sized(5.0F, 8.0F).setTrackingRange(11).build(acEntityKey("atlatitan")));
    public static final RegistryObject<EntityType<?>, EntityType<FallingTreeBlockEntity>> FALLING_TREE_BLOCK = DEF_REG.register("falling_tree_block", () -> (EntityType) EntityType.Builder.of(FallingTreeBlockEntity::new, MobCategory.MISC).sized(0.99F, 0.99F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("falling_tree_block")));
    public static final RegistryObject<EntityType<?>, EntityType<CrushedBlockEntity>> CRUSHED_BLOCK = DEF_REG.register("crushed_block", () -> (EntityType) EntityType.Builder.of(CrushedBlockEntity::new, MobCategory.MISC).sized(0.99F, 0.99F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("crushed_block")));
    public static final RegistryObject<EntityType<?>, EntityType<LimestoneSpearEntity>> LIMESTONE_SPEAR = DEF_REG.register("limestone_spear", () -> (EntityType) EntityType.Builder.of(LimestoneSpearEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("limestone_spear")));
    public static final RegistryObject<EntityType<?>, EntityType<ExtinctionSpearEntity>> EXTINCTION_SPEAR = DEF_REG.register("extinction_spear", () -> (EntityType) EntityType.Builder.of(ExtinctionSpearEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).fireImmune().build(acEntityKey("extinction_spear")));
    public static final RegistryObject<EntityType<?>, EntityType<DinosaurSpiritEntity>> DINOSAUR_SPIRIT = DEF_REG.register("dinosaur_spirit", () -> (EntityType) EntityType.Builder.of(DinosaurSpiritEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).fireImmune().build(acEntityKey("dinosaur_spirit")));
    public static final RegistryObject<EntityType<?>, EntityType<NuclearExplosionEntity>> NUCLEAR_EXPLOSION = DEF_REG.register("nuclear_explosion", () -> (EntityType) EntityType.Builder.of(NuclearExplosionEntity::new, MobCategory.MISC).sized(0.99F, 0.99F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("nuclear_explosion")));
    public static final RegistryObject<EntityType<?>, EntityType<NuclearBombEntity>> NUCLEAR_BOMB = DEF_REG.register("nuclear_bomb", () -> (EntityType) EntityType.Builder.of(NuclearBombEntity::new, MobCategory.MISC).sized(0.98F, 0.98F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("nuclear_bomb")));
    public static final RegistryObject<EntityType<?>, EntityType<NucleeperEntity>> NUCLEEPER = DEF_REG.register("nucleeper", () -> (EntityType) EntityType.Builder.of(NucleeperEntity::new, MobCategory.MONSTER).sized(0.98F, 3.95F).build(acEntityKey("nucleeper")));
    public static final RegistryObject<EntityType<?>, EntityType<RadgillEntity>> RADGILL = DEF_REG.register("radgill", () -> (EntityType) EntityType.Builder.of(RadgillEntity::new, MobCategory.WATER_AMBIENT).sized(0.9F, 0.6F).build(acEntityKey("radgill")));
    public static final RegistryObject<EntityType<?>, EntityType<BrainiacEntity>> BRAINIAC = DEF_REG.register("brainiac", () -> (EntityType) EntityType.Builder.of(BrainiacEntity::new, MobCategory.MONSTER).sized(1.3F, 2.5F).build(acEntityKey("brainiac")));
    public static final RegistryObject<EntityType<?>, EntityType<ThrownWasteDrumEntity>> THROWN_WASTE_DRUM = DEF_REG.register("thrown_waste_drum", () -> (EntityType) EntityType.Builder.of(ThrownWasteDrumEntity::new, MobCategory.MISC).sized(0.98F, 0.98F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("thrown_waste_drum")));
    public static final RegistryObject<EntityType<?>, EntityType<GammaroachEntity>> GAMMAROACH = DEF_REG.register("gammaroach", () -> (EntityType) EntityType.Builder.of(GammaroachEntity::new, MobCategory.AMBIENT).sized(1.25F, 0.9F).build(acEntityKey("gammaroach")));
    public static final RegistryObject<EntityType<?>, EntityType<RaycatEntity>> RAYCAT = DEF_REG.register("raycat", () -> (EntityType) EntityType.Builder.of(RaycatEntity::new, CAVE_CREATURE).sized(0.85F, 0.6F).build(acEntityKey("raycat")));
    public static final RegistryObject<EntityType<?>, EntityType<CinderBrickEntity>> CINDER_BRICK = DEF_REG.register("cinder_brick", () -> (EntityType) EntityType.Builder.of(CinderBrickEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("cinder_brick")));
    public static final RegistryObject<EntityType<?>, EntityType<TremorzillaEntity>> TREMORZILLA = DEF_REG.register("tremorzilla", () -> (EntityType) EntityType.Builder.of(TremorzillaEntity::new, CAVE_CREATURE).sized(4.5F, 11F).setTrackingRange(11).fireImmune().build(acEntityKey("tremorzilla")));
    public static final RegistryObject<EntityType<?>, EntityType<LanternfishEntity>> LANTERNFISH = DEF_REG.register("lanternfish", () -> (EntityType) EntityType.Builder.of(LanternfishEntity::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.4F).build(acEntityKey("lanternfish")));
    public static final RegistryObject<EntityType<?>, EntityType<SeaPigEntity>> SEA_PIG = DEF_REG.register("sea_pig", () -> (EntityType) EntityType.Builder.of(SeaPigEntity::new, DEEP_SEA_CREATURE).sized(0.5F, 0.65F).build(acEntityKey("sea_pig")));
    public static final RegistryObject<EntityType<?>, EntityType<SubmarineEntity>> SUBMARINE = DEF_REG.register("submarine", () -> (EntityType) EntityType.Builder.of(SubmarineEntity::new, MobCategory.MISC).sized(3.5F, 3.3F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("submarine")));
    public static final RegistryObject<EntityType<?>, EntityType<HullbreakerEntity>> HULLBREAKER = DEF_REG.register("hullbreaker", () -> (EntityType) EntityType.Builder.of(HullbreakerEntity::new, MobCategory.UNDERGROUND_WATER_CREATURE).sized(4.65F, 4.5F).setShouldReceiveVelocityUpdates(true).clientTrackingRange(20).build(acEntityKey("hullbreaker")));
    public static final RegistryObject<EntityType<?>, EntityType<GossamerWormEntity>> GOSSAMER_WORM = DEF_REG.register("gossamer_worm", () -> (EntityType) EntityType.Builder.of(GossamerWormEntity::new, DEEP_SEA_CREATURE).sized(1.15F, 0.5F).build(acEntityKey("gossamer_worm")));
    public static final RegistryObject<EntityType<?>, EntityType<TripodfishEntity>> TRIPODFISH = DEF_REG.register("tripodfish", () -> (EntityType) EntityType.Builder.of(TripodfishEntity::new, DEEP_SEA_CREATURE).sized(0.95F, 0.5F).build(acEntityKey("tripodfish")));
    public static final RegistryObject<EntityType<?>, EntityType<DeepOneEntity>> DEEP_ONE = DEF_REG.register("deep_one", () -> (EntityType) EntityType.Builder.of(DeepOneEntity::new, MobCategory.MONSTER).sized(0.9F, 2.2F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("deep_one")));
    public static final RegistryObject<EntityType<?>, EntityType<InkBombEntity>> INK_BOMB = DEF_REG.register("ink_bomb", () -> (EntityType) EntityType.Builder.of(InkBombEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("ink_bomb")));
    public static final RegistryObject<EntityType<?>, EntityType<DeepOneKnightEntity>> DEEP_ONE_KNIGHT = DEF_REG.register("deep_one_knight", () -> (EntityType) EntityType.Builder.of(DeepOneKnightEntity::new, MobCategory.MONSTER).sized(1.15F, 2.5F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("deep_one_knight")));
    public static final RegistryObject<EntityType<?>, EntityType<DeepOneMageEntity>> DEEP_ONE_MAGE = DEF_REG.register("deep_one_mage", () -> (EntityType) EntityType.Builder.of(DeepOneMageEntity::new, MobCategory.MONSTER).sized(1.35F, 2.5F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("deep_one_mage")));
    public static final RegistryObject<EntityType<?>, EntityType<WaterBoltEntity>> WATER_BOLT = DEF_REG.register("water_bolt", () -> (EntityType) EntityType.Builder.of(WaterBoltEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("water_bolt")));
    public static final RegistryObject<EntityType<?>, EntityType<WaveEntity>> WAVE = DEF_REG.register("wave", () -> (EntityType) EntityType.Builder.of(WaveEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("wave")));
    public static final RegistryObject<EntityType<?>, EntityType<MineGuardianEntity>> MINE_GUARDIAN = DEF_REG.register("mine_guardian", () -> (EntityType) EntityType.Builder.of(MineGuardianEntity::new, MobCategory.MONSTER).sized(1.3F, 1.3F).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("mine_guardian")));
    public static final RegistryObject<EntityType<?>, EntityType<MineGuardianAnchorEntity>> MINE_GUARDIAN_ANCHOR = DEF_REG.register("mine_guardian_anchor", () -> (EntityType) EntityType.Builder.of(MineGuardianAnchorEntity::new, MobCategory.MISC).sized(0.6F, 1.35F).build(acEntityKey("mine_guardian_anchor")));
    public static final RegistryObject<EntityType<?>, EntityType<DepthChargeEntity>> DEPTH_CHARGE = DEF_REG.register("depth_charge", () -> (EntityType) EntityType.Builder.of(DepthChargeEntity::new, MobCategory.MISC).sized(0.7F, 0.7F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("depth_charge")));
    public static final RegistryObject<EntityType<?>, EntityType<FloaterEntity>> FLOATER = DEF_REG.register("floater", () -> (EntityType) EntityType.Builder.of(FloaterEntity::new, MobCategory.MISC).sized(0.98F, 0.98F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("nuclear_bomb")));
    public static final RegistryObject<EntityType<?>, EntityType<GuanoEntity>> GUANO = DEF_REG.register("guano", () -> (EntityType) EntityType.Builder.of(GuanoEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("guano")));
    public static final RegistryObject<EntityType<?>, EntityType<FallingGuanoEntity>> FALLING_GUANO = DEF_REG.register("falling_guano", () -> (EntityType) EntityType.Builder.of(FallingGuanoEntity::new, MobCategory.MISC).sized(0.8F, 0.9F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("falling_guano")));
    public static final RegistryObject<EntityType<?>, EntityType<GloomothEntity>> GLOOMOTH = DEF_REG.register("gloomoth", () -> (EntityType) EntityType.Builder.of(GloomothEntity::new, MobCategory.AMBIENT).sized(0.99F, 0.99F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("gloomoth")));
    public static final RegistryObject<EntityType<?>, EntityType<UnderzealotEntity>> UNDERZEALOT = DEF_REG.register("underzealot", () -> (EntityType) EntityType.Builder.of(UnderzealotEntity::new, MobCategory.MONSTER).sized(0.8F, 1.2F).build(acEntityKey("underzealot")));
    public static final RegistryObject<EntityType<?>, EntityType<WatcherEntity>> WATCHER = DEF_REG.register("watcher", () -> (EntityType) EntityType.Builder.of(WatcherEntity::new, MobCategory.MONSTER).sized(0.9F, 1.9F).build(acEntityKey("watcher")));
    public static final RegistryObject<EntityType<?>, EntityType<CorrodentEntity>> CORRODENT = DEF_REG.register("corrodent", () -> (EntityType) EntityType.Builder.of(CorrodentEntity::new, MobCategory.MONSTER).sized(0.9F, 0.9F).build(acEntityKey("corrodent")));
    public static final RegistryObject<EntityType<?>, EntityType<VesperEntity>> VESPER = DEF_REG.register("vesper", () -> (EntityType) EntityType.Builder.of(VesperEntity::new, MobCategory.MONSTER).sized(1.2F, 1.65F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("vesper")));
    public static final RegistryObject<EntityType<?>, EntityType<ForsakenEntity>> FORSAKEN = DEF_REG.register("forsaken", () -> (EntityType) EntityType.Builder.of(ForsakenEntity::new, MobCategory.MONSTER).sized(3F, 3.5F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("forsaken")));
    public static final RegistryObject<EntityType<?>, EntityType<BeholderEyeEntity>> BEHOLDER_EYE = DEF_REG.register("beholder_eye", () -> (EntityType) EntityType.Builder.of(BeholderEyeEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).build(acEntityKey("beholder_eye")));
    public static final RegistryObject<EntityType<?>, EntityType<DesolateDaggerEntity>> DESOLATE_DAGGER = DEF_REG.register("desolate_dagger", () -> (EntityType) EntityType.Builder.of(DesolateDaggerEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("desolate_dagger")));
    public static final RegistryObject<EntityType<?>, EntityType<BurrowingArrowEntity>> BURROWING_ARROW = DEF_REG.register("burrowing_arrow", () -> (EntityType) EntityType.Builder.of(BurrowingArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("burrowing_arrow")));
    public static final RegistryObject<EntityType<?>, EntityType<DarkArrowEntity>> DARK_ARROW = DEF_REG.register("dark_arrow", () -> (EntityType) EntityType.Builder.of(DarkArrowEntity::new, MobCategory.MISC).sized(1.1F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("dark_arrow")));
    public static final RegistryObject<EntityType<?>, EntityType<SweetishFishEntity>> SWEETISH_FISH = DEF_REG.register("sweetish_fish", () -> (EntityType) EntityType.Builder.of(SweetishFishEntity::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.45F).build(acEntityKey("sweetish_fish")));
    public static final RegistryObject<EntityType<?>, EntityType<CaniacEntity>> CANIAC = DEF_REG.register("caniac", () -> (EntityType) EntityType.Builder.of(CaniacEntity::new, MobCategory.MONSTER).sized(0.9F, 2.3F).setTrackingRange(12).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).build(acEntityKey("caniac")));
    public static final RegistryObject<EntityType<?>, EntityType<GumbeeperEntity>> GUMBEEPER = DEF_REG.register("gumbeeper", () -> (EntityType) EntityType.Builder.of(GumbeeperEntity::new, MobCategory.MONSTER).sized(0.8F, 1.6F).build(acEntityKey("gumbeeper")));
    public static final RegistryObject<EntityType<?>, EntityType<GumballEntity>> GUMBALL = DEF_REG.register("gumball", () -> (EntityType) EntityType.Builder.of(GumballEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("gumball")));
    public static final RegistryObject<EntityType<?>, EntityType<CandicornEntity>> CANDICORN = DEF_REG.register("candicorn", () -> (EntityType) EntityType.Builder.of(CandicornEntity::new, CAVE_CREATURE).sized(1.7F, 2.25F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("candicorn")));
    public static final RegistryObject<EntityType<?>, EntityType<GumWormEntity>> GUM_WORM = DEF_REG.register("gum_worm", () -> (EntityType) EntityType.Builder.of(GumWormEntity::new, MobCategory.MONSTER).sized(3.5F, 2.7F).setTrackingRange(14).setShouldReceiveVelocityUpdates(true).setUpdateInterval(1).fireImmune().build(acEntityKey("gum_worm")));
    public static final RegistryObject<EntityType<?>, EntityType<GumWormSegmentEntity>> GUM_WORM_SEGMENT = DEF_REG.register("gum_worm_segment", () -> (EntityType) EntityType.Builder.of(GumWormSegmentEntity::new, MobCategory.MISC).sized(2.0F, 2.0F).setTrackingRange(14).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).fireImmune().build(acEntityKey("gumball")));
    public static final RegistryObject<EntityType<?>, EntityType<CaramelCubeEntity>> CARAMEL_CUBE = DEF_REG.register("caramel_cube", () -> (EntityType) EntityType.Builder.of(CaramelCubeEntity::new, MobCategory.MONSTER).sized(0.8F, 0.8F).build(acEntityKey("caramel_cube")));
    public static final RegistryObject<EntityType<?>, EntityType<MeltedCaramelEntity>> MELTED_CARAMEL = DEF_REG.register("melted_caramel", () -> (EntityType) EntityType.Builder.of(MeltedCaramelEntity::new, MobCategory.MISC).sized(0.99F, 0.1F).build(acEntityKey("melted_caramel")));
    public static final RegistryObject<EntityType<?>, EntityType<GummyBearEntity>> GUMMY_BEAR = DEF_REG.register("gummy_bear", () -> (EntityType) EntityType.Builder.of(GummyBearEntity::new, CAVE_CREATURE).sized(1.45F, 1.2F).build(acEntityKey("gummy_bear")));
    public static final RegistryObject<EntityType<?>, EntityType<LicowitchEntity>> LICOWITCH = DEF_REG.register("licowitch", () -> (EntityType) EntityType.Builder.of(LicowitchEntity::new, MobCategory.MONSTER).sized(0.8F, 1.9F).build(acEntityKey("licowitch")));
    public static final RegistryObject<EntityType<?>, EntityType<SpinningPeppermintEntity>> SPINNING_PEPPERMINT = DEF_REG.register("spinning_peppermint", () -> (EntityType) EntityType.Builder.of(SpinningPeppermintEntity::new, MobCategory.MISC).sized(0.8F, 0.4F).build(acEntityKey("spinning_peppermint")));
    public static final RegistryObject<EntityType<?>, EntityType<SugarStaffHexEntity>> SUGAR_STAFF_HEX = DEF_REG.register("sugar_staff_hex", () -> (EntityType) EntityType.Builder.of(SugarStaffHexEntity::new, MobCategory.MISC).sized(4.0F, 0.25F).build(acEntityKey("sugar_staff_hex")));
    public static final RegistryObject<EntityType<?>, EntityType<GingerbreadManEntity>> GINGERBREAD_MAN = DEF_REG.register("gingerbread_man", () -> (EntityType) EntityType.Builder.of(GingerbreadManEntity::new, MobCategory.MONSTER).sized(0.5F, 0.9F).build(acEntityKey("gingerbread_man")));
    public static final RegistryObject<EntityType<?>, EntityType<ThrownIceCreamScoopEntity>> THROWN_ICE_CREAM_SCOOP = DEF_REG.register("thrown_ice_cream_scoop", () -> (EntityType) EntityType.Builder.of(ThrownIceCreamScoopEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("thrown_ice_cream_scoop")));
    public static final RegistryObject<EntityType<?>, EntityType<FallingFrostmintEntity>> FALLING_FROSTMINT = DEF_REG.register("falling_frostmint", () -> (EntityType) EntityType.Builder.of(FallingFrostmintEntity::new, MobCategory.MISC).sized(0.8F, 0.9F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("falling_frostmint")));
    public static final RegistryObject<EntityType<?>, EntityType<CandyCaneHookEntity>> CANDY_CANE_HOOK = DEF_REG.register("candy_cane_hook", () -> (EntityType) EntityType.Builder.of(CandyCaneHookEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).updateInterval(10).clientTrackingRange(20).build(acEntityKey("candy_cane_hook")));
    public static final RegistryObject<EntityType<?>, EntityType<SodaBottleRocketEntity>> SODA_BOTTLE_ROCKET = DEF_REG.register("soda_bottle_rocket", () -> (EntityType) EntityType.Builder.of(SodaBottleRocketEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("soda_bottle_rocket")));
    public static final RegistryObject<EntityType<?>, EntityType<FrostmintSpearEntity>> FROSTMINT_SPEAR = DEF_REG.register("frostmint_spear", () -> (EntityType) EntityType.Builder.of(FrostmintSpearEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).build(acEntityKey("frostmint_spear")));

    public static void buildAttributes(java.util.function.BiConsumer<EntityType<? extends net.minecraft.world.entity.LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier> put) {
        put.accept(TELETOR.get(), TeletorEntity.createAttributes().build());
        put.accept(MAGNETRON.get(), MagnetronEntity.createAttributes().build());
        put.accept(BOUNDROID.get(), BoundroidEntity.createAttributes().build());
        put.accept(BOUNDROID_WINCH.get(), BoundroidEntity.createAttributes().build());
        put.accept(FERROUSLIME.get(), FerrouslimeEntity.createAttributes().build());
        put.accept(NOTOR.get(), NotorEntity.createAttributes().build());
        put.accept(SUBTERRANODON.get(), SubterranodonEntity.createAttributes().build());
        put.accept(VALLUMRAPTOR.get(), VallumraptorEntity.createAttributes().build());
        put.accept(GROTTOCERATOPS.get(), GrottoceratopsEntity.createAttributes().build());
        put.accept(TRILOCARIS.get(), TrilocarisEntity.createAttributes().build());
        put.accept(TREMORSAURUS.get(), TremorsaurusEntity.createAttributes().build());
        put.accept(RELICHEIRUS.get(), RelicheirusEntity.createAttributes().build());
        put.accept(LUXTRUCTOSAURUS.get(), LuxtructosaurusEntity.createAttributes().build());
        put.accept(ATLATITAN.get(), AtlatitanEntity.createAttributes().build());
        put.accept(NUCLEEPER.get(), NucleeperEntity.createAttributes().build());
        put.accept(RADGILL.get(), RadgillEntity.createAttributes().build());
        put.accept(BRAINIAC.get(), BrainiacEntity.createAttributes().build());
        put.accept(GAMMAROACH.get(), GammaroachEntity.createAttributes().build());
        put.accept(RAYCAT.get(), RaycatEntity.createAttributes().build());
        put.accept(TREMORZILLA.get(), TremorzillaEntity.createAttributes().build());
        put.accept(LANTERNFISH.get(), LanternfishEntity.createAttributes().build());
        put.accept(SEA_PIG.get(), SeaPigEntity.createAttributes().build());
        put.accept(HULLBREAKER.get(), HullbreakerEntity.createAttributes().build());
        put.accept(GOSSAMER_WORM.get(), GossamerWormEntity.createAttributes().build());
        put.accept(TRIPODFISH.get(), TripodfishEntity.createAttributes().build());
        put.accept(DEEP_ONE.get(), DeepOneEntity.createAttributes().build());
        put.accept(DEEP_ONE_KNIGHT.get(), DeepOneKnightEntity.createAttributes().build());
        put.accept(DEEP_ONE_MAGE.get(), DeepOneMageEntity.createAttributes().build());
        put.accept(MINE_GUARDIAN.get(), MineGuardianEntity.createAttributes().build());
        put.accept(GLOOMOTH.get(), GloomothEntity.createAttributes().build());
        put.accept(UNDERZEALOT.get(), UnderzealotEntity.createAttributes().build());
        put.accept(WATCHER.get(), WatcherEntity.createAttributes().build());
        put.accept(CORRODENT.get(), CorrodentEntity.createAttributes().build());
        put.accept(VESPER.get(), VesperEntity.createAttributes().build());
        put.accept(FORSAKEN.get(), ForsakenEntity.createAttributes().build());
        put.accept(SWEETISH_FISH.get(), SweetishFishEntity.createAttributes().build());
        put.accept(CANIAC.get(), CaniacEntity.createAttributes().build());
        put.accept(GUMBEEPER.get(), GumbeeperEntity.createAttributes().build());
        put.accept(CANDICORN.get(), CandicornEntity.createAttributes().build());
        put.accept(GUM_WORM.get(), GumWormEntity.createAttributes().build());
        put.accept(CARAMEL_CUBE.get(), CaramelCubeEntity.createAttributes().build());
        put.accept(GUMMY_BEAR.get(), GummyBearEntity.createAttributes().build());
        put.accept(LICOWITCH.get(), LicowitchEntity.createAttributes().build());
        put.accept(GINGERBREAD_MAN.get(), GingerbreadManEntity.createAttributes().build());
    }

    public static void registerSpawnPlacements(SpawnPlacementRegister register) {
        // Custom spawn placement types for acid and soda fluids are defined in ACSpawnPlacementTypes.
        // Magnetic Caves monsters use checkMagneticCaveSpawnRules to allow spawning in lit areas (Tesla Bulbs etc.)
        register.register(TELETOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TeletorEntity::checkMagneticCaveSpawnRules);
        register.register(MAGNETRON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MagnetronEntity::checkMagneticCaveSpawnRules);
        register.register(BOUNDROID.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BoundroidEntity::checkMagneticCaveSpawnRules);
        register.register(FERROUSLIME.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FerrouslimeEntity::checkMagneticCaveSpawnRules);
        register.register(NOTOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, NotorEntity::checkNotorSpawnRules);
        register.register(SUBTERRANODON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SubterranodonEntity::checkSubterranodonSpawnRules);
        register.register(VALLUMRAPTOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VallumraptorEntity::checkPrehistoricSpawnRules);
        register.register(GROTTOCERATOPS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GrottoceratopsEntity::checkPrehistoricSpawnRules);
        register.register(TRILOCARIS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TrilocarisEntity::checkTrilocarisSpawnRules);
        register.register(TREMORSAURUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TremorsaurusEntity::checkPrehistoricSpawnRules);
        register.register(RELICHEIRUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RelicheirusEntity::checkPrehistoricSpawnRules);
        register.register(LUXTRUCTOSAURUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LuxtructosaurusEntity::checkPrehistoricSpawnRules);
        register.register(ATLATITAN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AtlatitanEntity::checkPrehistoricPostBossSpawnRules);
        register.register(NUCLEEPER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, NucleeperEntity::checkMonsterSpawnRules);
        register.register(RADGILL.get(), ACSpawnPlacementTypes.IN_ACID, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RadgillEntity::checkRadgillSpawnRules);
        register.register(BRAINIAC.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BrainiacEntity::checkMonsterSpawnRules);
        register.register(GAMMAROACH.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GammaroachEntity::checkGammaroachSpawnRules);
        register.register(RAYCAT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RaycatEntity::checkRaycatSpawnRules);
        register.register(LANTERNFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternfishEntity::checkLanternfishSpawnRules);
        register.register(SEA_PIG.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaPigEntity::checkSeaPigSpawnRules);
        register.register(HULLBREAKER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HullbreakerEntity::checkHullbreakerSpawnRules);
        register.register(GOSSAMER_WORM.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GossamerWormEntity::checkGossamerWormSpawnRules);
        register.register(TRIPODFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TripodfishEntity::checkTripodfishSpawnRules);
        register.register(DEEP_ONE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeepOneBaseEntity::checkDeepOneSpawnRules);
        register.register(DEEP_ONE_KNIGHT.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeepOneBaseEntity::checkDeepOneSpawnRules);
        register.register(DEEP_ONE_MAGE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeepOneBaseEntity::checkDeepOneSpawnRules);
        register.register(MINE_GUARDIAN.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MineGuardianEntity::checkMineGuardianSpawnRules);
        register.register(GLOOMOTH.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GloomothEntity::checkGloomothSpawnRules);
        register.register(UNDERZEALOT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, UnderzealotEntity::checkUnderzealotSpawnRules);
        register.register(WATCHER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WatcherEntity::checkWatcherSpawnRules);
        register.register(CORRODENT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CorrodentEntity::checkCorrodentSpawnRules);
        register.register(VESPER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VesperEntity::checkVesperSpawnRules);
        register.register(FORSAKEN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ForsakenEntity::checkForsakenSpawnRules);
        register.register(SWEETISH_FISH.get(), ACSpawnPlacementTypes.IN_PURPLE_SODA, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SweetishFishEntity::checkSweetishFishSpawnRules);
        register.register(CANIAC.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CaniacEntity::checkCaniacSpawnRules);
        register.register(GUMBEEPER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GumbeeperEntity::checkGumbeeperSpawnRules);
        register.register(CANDICORN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CandicornEntity::checkCandicornSpawnRules);
        register.register(GUM_WORM.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GumWormEntity::checkGumWormSpawnRules);
        register.register(CARAMEL_CUBE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CaramelCubeEntity::checkCaramelCubeSpawnRules);
        register.register(GUMMY_BEAR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GummyBearEntity::checkGummyBearSpawnRules);
        register.register(LICOWITCH.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LicowitchEntity::checkLicowitchSpawnRules);
        register.register(GINGERBREAD_MAN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GingerbreadManEntity::checkGingerbreadManSpawnRules);
    }
}

