package com.github.alexmodguy.alexscaves.server.item;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.server.block.LecternBooks;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.*;
import com.github.alexmodguy.alexscaves.server.entity.util.AlexsCavesBoat;
import com.github.alexmodguy.alexscaves.server.entity.util.GummyColors;
import com.github.alexmodguy.alexscaves.server.item.dispenser.FluidContainerDispenseItemBehavior;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACProjectileDispenseBehavior;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.core.*;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.core.dispenser.EquipmentDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Mob;

public class ACItemRegistry {
    private static Map<RegistryObject<Item, ? extends Item>, ResourceKey<Biome>> creativeTabSpawnEggMap = new LinkedHashMap<>();
    
    // Custom item rarities - uses NeoForge extensible enum system
    // Defined in ACRarityEnumParams and registered via META-INF/enumextensions.json
    // Use lazy initialization via getter methods to ensure enum extensions are applied first
    private static Rarity RARITY_DEMONIC_CACHE = null;
    private static Rarity RARITY_NUCLEAR_CACHE = null;
    private static Rarity RARITY_SWEET_CACHE = null;
    private static Rarity RARITY_RAINBOW_CACHE = null;
    
    public static Rarity getRarityDemonic() {
        if (RARITY_DEMONIC_CACHE == null) {
            RARITY_DEMONIC_CACHE = safeRarity("ALEXSCAVES_DEMONIC");
        }
        return RARITY_DEMONIC_CACHE;
    }

    public static Rarity getRarityNuclear() {
        if (RARITY_NUCLEAR_CACHE == null) {
            RARITY_NUCLEAR_CACHE = safeRarity("ALEXSCAVES_NUCLEAR");
        }
        return RARITY_NUCLEAR_CACHE;
    }

    public static Rarity getRaritySweet() {
        if (RARITY_SWEET_CACHE == null) {
            RARITY_SWEET_CACHE = safeRarity("ALEXSCAVES_SWEET");
        }
        return RARITY_SWEET_CACHE;
    }

    public static Rarity getRarityRainbow() {
        if (RARITY_RAINBOW_CACHE == null) {
            RARITY_RAINBOW_CACHE = safeRarity("ALEXSCAVES_RAINBOW");
        }
        return RARITY_RAINBOW_CACHE;
    }

    // AC's custom rarities are added by NeoForge enum-extension (enumextensions.json). Fabric has no enum
    // extension, so the Rarity COMPONENT falls back to the fanciest vanilla rarity there -- but the visible NAME
    // COLOUR is no longer wrong on Fabric, and enum extension is no longer the plan for it. Fabric repaints the
    // name after the fact at the three places vanilla tints one, selecting the ACRarityStyles operator by item
    // tag: see fabric ItemStackRarityNameMixin (getStyledHoverName / getDisplayName), fabric
    // client.HudSelectedItemNameMixin (extractSelectedItemName) and the four tags in ACTagRegistry
    // (DEMONIC_RARITY / NUCLEAR_RARITY / SWEET_RARITY / RAINBOW_RARITY). If you are here asking "why is this
    // item EPIC purple on Fabric", the answer is that it is missing from one of those four tag files.
    private static Rarity safeRarity(String name) {
        try {
            return Rarity.valueOf(name);
        } catch (IllegalArgumentException notExtended) {
            return Rarity.EPIC;
        }
    }
    
    public static final ACArmorMaterial PRIMORDIAL_ARMOR_MATERIAL = new ACArmorMaterial("primordial", 20, new int[]{3, 4, 3, 2}, 25, SoundEvents.ARMOR_EQUIP_LEATHER, 0F);
    public static final ACArmorMaterial HAZMAT_SUIT_ARMOR_MATERIAL = new ACArmorMaterial("hazmat_suit", 20, new int[]{2, 4, 5, 2}, 25, SoundEvents.ARMOR_EQUIP_IRON, 0.5F);
    public static final ACArmorMaterial DIVING_SUIT_ARMOR_MATERIAL = new ACArmorMaterial("diving_suit", 20, new int[]{2, 6, 5, 2}, 25, SoundEvents.ARMOR_EQUIP_IRON, 0.0F);
    public static final ACArmorMaterial DARKNESS_ARMOR_MATERIAL = new ACArmorMaterial("darkness", 15, new int[]{4, 5, 1, 1}, 40, SoundEvents.ARMOR_EQUIP_LEATHER, 0.5F);
    public static final ACArmorMaterial RAINBOUNCE_ARMOR_MATERIAL = new ACArmorMaterial("rainbounce", 6, new int[]{2, 2, 1, 2}, 40, SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F);
    public static final ACArmorMaterial GINGERBREAD_ARMOR_MATERIAL = new ACArmorMaterial("gingerbread", 10, new int[]{2, 4, 5, 2}, 25, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F);
    public static final RegistrationProvider<Item> DEF_REG = Registration.create(Registries.ITEM, AlexsCaves.MODID);

    private static ResourceKey<Item> itemKey(String name) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name));
    }

    public static final RegistryObject<Item, Item> ADVANCEMENT_TAB_ICON = DEF_REG.register("advancement_tab_icon", () -> new Item(new Item.Properties().setId(itemKey("advancement_tab_icon")).stacksTo(1).rarity(Rarity.UNCOMMON)));
    // Display-only items backing AC's advancement icons (replacing citadel:icon_item / citadel:effect_item).
    // They render whatever their ACDataComponentRegistry.ICON_LOCATION / DISPLAY_EFFECT component points at, via
    // the alexscaves:istack special model renderer. Never obtainable in game.
    public static final RegistryObject<Item, Item> ICON_ITEM = DEF_REG.register("icon_item", () -> new Item(new Item.Properties().setId(itemKey("icon_item")).stacksTo(1)));
    public static final RegistryObject<Item, Item> EFFECT_ITEM = DEF_REG.register("effect_item", () -> new Item(new Item.Properties().setId(itemKey("effect_item")).stacksTo(1)));
    public static final RegistryObject<Item, Item> CAVE_TABLET = DEF_REG.register("cave_tablet", () -> new CaveInfoItem(new Item.Properties().setId(itemKey("cave_tablet")), true));
    public static final RegistryObject<Item, Item> CAVE_CODEX = DEF_REG.register("cave_codex", () -> new CaveInfoItem(new Item.Properties().setId(itemKey("cave_codex")), false));
    public static final RegistryObject<Item, Item> CAVE_BOOK = DEF_REG.register("cave_book", () -> new CaveBookItem(new Item.Properties().setId(itemKey("cave_book"))));
    public static final RegistryObject<Item, Item> CAVE_MAP = DEF_REG.register("cave_map", () -> new CaveMapItem(new Item.Properties().setId(itemKey("cave_map")).stacksTo(1)));
    public static final RegistryObject<Item, Item> CAVE_MAP_SPRITE = DEF_REG.register("cave_map_inventory", () -> new Item(new Item.Properties().setId(itemKey("cave_map_inventory"))));
    public static final RegistryObject<Item, Item> CAVE_MAP_LOADING_SPRITE = DEF_REG.register("cave_map_loading", () -> new Item(new Item.Properties().setId(itemKey("cave_map_loading"))));
    public static final RegistryObject<Item, Item> CAVE_MAP_FILLED_SPRITE = DEF_REG.register("cave_map_filled", () -> new Item(new Item.Properties().setId(itemKey("cave_map_filled"))));
    public static final RegistryObject<Item, Item> RAW_SCARLET_NEODYMIUM = DEF_REG.register("raw_scarlet_neodymium", () -> new Item(new Item.Properties().setId(itemKey("raw_scarlet_neodymium"))));
    public static final RegistryObject<Item, Item> RAW_AZURE_NEODYMIUM = DEF_REG.register("raw_azure_neodymium", () -> new Item(new Item.Properties().setId(itemKey("raw_azure_neodymium"))));
    public static final RegistryObject<Item, Item> SCARLET_NEODYMIUM_INGOT = DEF_REG.register("scarlet_neodymium_ingot", () -> new Item(new Item.Properties().setId(itemKey("scarlet_neodymium_ingot"))));
    public static final RegistryObject<Item, Item> AZURE_NEODYMIUM_INGOT = DEF_REG.register("azure_neodymium_ingot", () -> new Item(new Item.Properties().setId(itemKey("azure_neodymium_ingot"))));
    public static final RegistryObject<Item, Item> TELECORE = DEF_REG.register("telecore", () -> new Item(new Item.Properties().setId(itemKey("telecore"))));
    public static final RegistryObject<Item, Item> NOTOR_COMPONENT = DEF_REG.register("notor_gizmo", () -> new Item(new Item.Properties().setId(itemKey("notor_gizmo"))));
    public static final RegistryObject<Item, Item> HEAVYWEIGHT = DEF_REG.register("heavyweight", () -> new Item(new Item.Properties().setId(itemKey("heavyweight"))));
    public static final RegistryObject<Item, Item> FERROUSLIME_BALL = DEF_REG.register("ferrouslime_ball", () -> new Item(new Item.Properties().setId(itemKey("ferrouslime_ball"))));
    public static final RegistryObject<Item, Item> QUARRY_SMASHER = DEF_REG.register("quarry_smasher", () -> new QuarrySmasherItem(new Item.Properties().setId(itemKey("quarry_smasher")).stacksTo(1)));
    public static final RegistryObject<Item, Item> HOLOCODER = DEF_REG.register("holocoder", () -> new HolocoderItem(new Item.Properties().setId(itemKey("holocoder")).stacksTo(1)));
    public static final RegistryObject<Item, Item> SEEKING_ARROW = DEF_REG.register("seeking_arrow", () -> new SeekingArrowItem(new Item.Properties().setId(itemKey("seeking_arrow"))));
    public static final RegistryObject<Item, Item> GALENA_GAUNTLET = DEF_REG.register("galena_gauntlet", () -> new GalenaGauntletItem(new Item.Properties().setId(itemKey("galena_gauntlet"))));
    public static final RegistryObject<Item, Item> RESISTOR_SHIELD = DEF_REG.register("resistor_shield", () -> new ResistorShieldItem(new Item.Properties().setId(itemKey("resistor_shield"))));
    public static final RegistryObject<Item, Item> POLARITY_ARMOR_TRIM_SMITHING_TEMPLATE = DEF_REG.register("polarity_armor_trim_smithing_template", () -> SmithingTemplateItem.createArmorTrimTemplate(new Item.Properties().setId(itemKey("polarity_armor_trim_smithing_template"))));
    public static final RegistryObject<Item, Item> PEWEN_DOOR = DEF_REG.register("pewen_door", () -> new DoubleHighBlockItem(ACBlockRegistry.PEWEN_DOOR.get(), (new Item.Properties().useBlockDescriptionPrefix().setId(itemKey("pewen_door")))));
    public static final RegistryObject<Item, Item> PEWEN_SIGN = DEF_REG.register("pewen_sign", () -> new SignItem(ACBlockRegistry.PEWEN_SIGN.get(), ACBlockRegistry.PEWEN_WALL_SIGN.get(), (new Item.Properties().useBlockDescriptionPrefix().setId(itemKey("pewen_sign"))).stacksTo(16)));
    public static final RegistryObject<Item, Item> PEWEN_HANGING_SIGN = DEF_REG.register("pewen_hanging_sign", () -> new HangingSignItem(ACBlockRegistry.PEWEN_HANGING_SIGN.get(), ACBlockRegistry.PEWEN_WALL_HANGING_SIGN.get(), (new Item.Properties().useBlockDescriptionPrefix().setId(itemKey("pewen_hanging_sign"))).stacksTo(16)));
    public static final RegistryObject<Item, Item> PEWEN_BOAT = DEF_REG.register("pewen_boat", () -> new CaveBoatItem(false, AlexsCavesBoat.Type.PEWEN, new Item.Properties().setId(itemKey("pewen_boat")).stacksTo(1)));
    public static final RegistryObject<Item, Item> PEWEN_CHEST_BOAT = DEF_REG.register("pewen_chest_boat", () -> new CaveBoatItem(true, AlexsCavesBoat.Type.PEWEN, new Item.Properties().setId(itemKey("pewen_chest_boat")).stacksTo(1)));
    public static final RegistryObject<Item, Item> TRILOCARIS_BUCKET = DEF_REG.register("trilocaris_bucket", () -> new ModFishBucketItem(ACEntityRegistry.TRILOCARIS, () -> Fluids.WATER, new Item.Properties().setId(itemKey("trilocaris_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> TRILOCARIS_TAIL = DEF_REG.register("trilocaris_tail", () -> new Item(new Item.Properties().setId(itemKey("trilocaris_tail")).food(ACFoods.TRILOCARIS_TAIL)));
    public static final RegistryObject<Item, Item> COOKED_TRILOCARIS_TAIL = DEF_REG.register("cooked_trilocaris_tail", () -> new Item(new Item.Properties().setId(itemKey("cooked_trilocaris_tail")).food(ACFoods.TRILOCARIS_TAIL_COOKED)));
    public static final RegistryObject<Item, Item> PINE_NUTS = DEF_REG.register("pine_nuts", () -> new Item(new Item.Properties().setId(itemKey("pine_nuts")).food(ACFoods.PINE_NUTS)));
    public static final RegistryObject<Item, Item> PEWEN_SAP = DEF_REG.register("pewen_sap", () -> new Item(new Item.Properties().setId(itemKey("pewen_sap"))));
    public static final RegistryObject<Item, Item> AMBER_CURIOSITY = DEF_REG.register("amber_curiosity", () -> new Item(new Item.Properties().setId(itemKey("amber_curiosity"))));
    public static final RegistryObject<Item, Item> DINOSAUR_NUGGET = DEF_REG.register("dinosaur_nugget", () -> new Item(new Item.Properties().setId(itemKey("dinosaur_nugget")).food(ACFoods.DINOSAUR_NUGGETS)));
    public static final RegistryObject<Item, Item> SERENE_SALAD = DEF_REG.register("serene_salad", () -> new PrehistoricMixtureItem(new Item.Properties().setId(itemKey("serene_salad")).stacksTo(1).food(ACFoods.SERENE_SALAD)));
    public static final RegistryObject<Item, Item> SEETHING_STEW = DEF_REG.register("seething_stew", () -> new PrehistoricMixtureItem(new Item.Properties().setId(itemKey("seething_stew")).stacksTo(1).food(ACFoods.SEETHING_STEW, ACFoods.SEETHING_STEW_CONSUMABLE)));
    public static final RegistryObject<Item, Item> PRIMORDIAL_SOUP = DEF_REG.register("primordial_soup", () -> new PrehistoricMixtureItem(new Item.Properties().setId(itemKey("primordial_soup")).stacksTo(1).food(ACFoods.PRIMORDIAL_SOUP, ACFoods.PRIMORDIAL_SOUP_CONSUMABLE)));
    public static final RegistryObject<Item, Item> TOUGH_HIDE = DEF_REG.register("tough_hide", () -> new Item(new Item.Properties().setId(itemKey("tough_hide"))));
    public static final RegistryObject<Item, Item> HEAVY_BONE = DEF_REG.register("heavy_bone", () -> new Item(new Item.Properties().setId(itemKey("heavy_bone")).stacksTo(16)));
    public static final RegistryObject<Item, Item> PRIMITIVE_CLUB = DEF_REG.register("primitive_club", () -> new PrimitiveClubItem(new Item.Properties().setId(itemKey("primitive_club")).durability(120)));
    public static final RegistryObject<Item, Item> PRIMITIVE_CLUB_SPRITE = DEF_REG.register("primitive_club_inventory", () -> new Item(new Item.Properties().setId(itemKey("primitive_club_inventory"))));
    public static final RegistryObject<Item, Item> PRIMORDIAL_HELMET = DEF_REG.register("primordial_helmet", () -> new PrimordialArmorItem(new Item.Properties().setId(itemKey("primordial_helmet")), PRIMORDIAL_ARMOR_MATERIAL, ArmorType.HELMET));
    public static final RegistryObject<Item, Item> PRIMORDIAL_TUNIC = DEF_REG.register("primordial_tunic", () -> new PrimordialArmorItem(new Item.Properties().setId(itemKey("primordial_tunic")), PRIMORDIAL_ARMOR_MATERIAL, ArmorType.CHESTPLATE));
    public static final RegistryObject<Item, Item> PRIMORDIAL_PANTS = DEF_REG.register("primordial_pants", () -> new PrimordialArmorItem(new Item.Properties().setId(itemKey("primordial_pants")), PRIMORDIAL_ARMOR_MATERIAL, ArmorType.LEGGINGS));
    public static final RegistryObject<Item, Item> LIMESTONE_SPEAR = DEF_REG.register("limestone_spear", () -> new LimestoneSpearItem(new Item.Properties().setId(itemKey("limestone_spear")).stacksTo(16)));
    public static final RegistryObject<Item, Item> LIMESTONE_SPEAR_SPRITE = DEF_REG.register("limestone_spear_inventory", () -> new Item(new Item.Properties().setId(itemKey("limestone_spear_inventory"))));
    public static final RegistryObject<Item, Item> OMINOUS_CATALYST = DEF_REG.register("ominous_catalyst", () -> new Item(new Item.Properties().setId(itemKey("ominous_catalyst")).rarity(Rarity.UNCOMMON).fireResistant()));
    public static final RegistryObject<Item, Item> TECTONIC_SHARD = DEF_REG.register("tectonic_shard", () -> new Item(new Item.Properties().setId(itemKey("tectonic_shard")).rarity(getRarityDemonic()).fireResistant()));
    public static final RegistryObject<Item, Item> EXTINCTION_SPEAR = DEF_REG.register("extinction_spear", () -> new ExtinctionSpearItem(new Item.Properties().setId(itemKey("extinction_spear")).durability(1300).rarity(getRarityDemonic()).fireResistant()));
    public static final RegistryObject<Item, Item> EXTINCTION_SPEAR_SPRITE = DEF_REG.register("extinction_spear_inventory", () -> new Item(new Item.Properties().setId(itemKey("extinction_spear_inventory"))));
    public static final RegistryObject<Item, Item> DINOSAUR_POTTERY_SHERD = DEF_REG.register("dinosaur_pottery_sherd", () -> new Item(new Item.Properties().setId(itemKey("dinosaur_pottery_sherd"))));
    public static final RegistryObject<Item, Item> FOOTPRINT_POTTERY_SHERD = DEF_REG.register("footprint_pottery_sherd", () -> new Item(new Item.Properties().setId(itemKey("footprint_pottery_sherd"))));
    public static final RegistryObject<Item, Item> DINOSAUR_TRAIN = DEF_REG.register("dinosaur_train", () -> new Item(new Item.Properties().setId(itemKey("dinosaur_train")).stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item, Item> ACID_BUCKET = DEF_REG.register("acid_bucket", () -> new BucketItem(ACFluidRegistry.ACID_FLUID_SOURCE.get(), new Item.Properties().setId(itemKey("acid_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> RADGILL_BUCKET = DEF_REG.register("radgill_bucket", () -> new ModFishBucketItem(ACEntityRegistry.RADGILL, ACFluidRegistry.ACID_FLUID_SOURCE::get, new Item.Properties().setId(itemKey("radgill_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> RADGILL = DEF_REG.register("radgill", () -> new Item(new Item.Properties().setId(itemKey("radgill")).food(ACFoods.RADGILL, ACFoods.RADGILL_CONSUMABLE)));
    public static final RegistryObject<Item, Item> COOKED_RADGILL = DEF_REG.register("cooked_radgill", () -> new Item(new Item.Properties().setId(itemKey("cooked_radgill")).food(ACFoods.RADGILL_COOKED, ACFoods.RADGILL_COOKED_CONSUMABLE)));
    public static final RegistryObject<Item, Item> URANIUM = DEF_REG.register("uranium", () -> new RadioactiveItem(new Item.Properties().setId(itemKey("uranium")), 0.001F));
    public static final RegistryObject<Item, Item> URANIUM_SHARD = DEF_REG.register("uranium_shard", () -> new RadioactiveItem(new Item.Properties().setId(itemKey("uranium_shard")), 0.001F));
    public static final RegistryObject<Item, Item> SULFUR_DUST = DEF_REG.register("sulfur_dust", () -> new Item(new Item.Properties().setId(itemKey("sulfur_dust"))));
    public static final RegistryObject<Item, Item> RADON_BOTTLE = DEF_REG.register("radon_bottle", () -> new Item(new Item.Properties().setId(itemKey("radon_bottle")).craftRemainder(Items.GLASS_BOTTLE).stacksTo(16)));
    public static final RegistryObject<Item, Item> CINDER_BRICK = DEF_REG.register("cinder_brick", () -> new ThrownProjectileItem(new Item.Properties().setId(itemKey("cinder_brick")), player -> new CinderBrickEntity(player.level(), player), -20.0F, 0.65F, 0.9F));
    public static final RegistryObject<Item, Item> SPELUNKIE = DEF_REG.register("spelunkie", () -> new RadiationRemovingFoodItem(new Item.Properties().setId(itemKey("spelunkie")).food(ACFoods.SPELUNKIE)));
    public static final RegistryObject<Item, Item> SLAM = DEF_REG.register("slam", () -> new RadiationRemovingFoodItem(new Item.Properties().setId(itemKey("slam")).food(ACFoods.SLAM, ACFoods.SLAM_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GREEN_SOYLENT = DEF_REG.register("green_soylent", () -> new RadiationRemovingFoodItem(new Item.Properties().setId(itemKey("green_soylent")).food(ACFoods.SOYLENT_GREEN)));
    public static final RegistryObject<Item, Item> TOXIC_PASTE = DEF_REG.register("toxic_paste", () -> new Item(new Item.Properties().setId(itemKey("toxic_paste"))));
    public static final RegistryObject<Item, Item> POLYMER_PLATE = DEF_REG.register("polymer_plate", () -> new Item(new Item.Properties().setId(itemKey("polymer_plate"))));
    public static final RegistryObject<Item, Item> HAZMAT_MASK = DEF_REG.register("hazmat_mask", () -> new HazmatArmorItem(new Item.Properties().setId(itemKey("hazmat_mask")), HAZMAT_SUIT_ARMOR_MATERIAL, ArmorType.HELMET));
    public static final RegistryObject<Item, Item> HAZMAT_CHESTPLATE = DEF_REG.register("hazmat_chestplate", () -> new HazmatArmorItem(new Item.Properties().setId(itemKey("hazmat_chestplate")), HAZMAT_SUIT_ARMOR_MATERIAL, ArmorType.CHESTPLATE));
    public static final RegistryObject<Item, Item> HAZMAT_LEGGINGS = DEF_REG.register("hazmat_leggings", () -> new HazmatArmorItem(new Item.Properties().setId(itemKey("hazmat_leggings")), HAZMAT_SUIT_ARMOR_MATERIAL, ArmorType.LEGGINGS));
    public static final RegistryObject<Item, Item> HAZMAT_BOOTS = DEF_REG.register("hazmat_boots", () -> new HazmatArmorItem(new Item.Properties().setId(itemKey("hazmat_boots")), HAZMAT_SUIT_ARMOR_MATERIAL, ArmorType.BOOTS));
    public static final RegistryObject<Item, Item> FISSILE_CORE = DEF_REG.register("fissile_core", () -> new RadioactiveItem(new Item.Properties().setId(itemKey("fissile_core")).rarity(Rarity.UNCOMMON), 0.001F));
    public static final RegistryObject<Item, Item> CHARRED_REMNANT = DEF_REG.register("charred_remnant", () -> new RadioactiveItem(new Item.Properties().setId(itemKey("charred_remnant")), 0.0005F));
    public static final RegistryObject<Item, Item> REMOTE_DETONATOR = DEF_REG.register("remote_detonator", () -> new RemoteDetonatorItem(new Item.Properties().setId(itemKey("remote_detonator"))));
    public static final RegistryObject<Item, Item> RAYGUN = DEF_REG.register("raygun", () -> new RaygunItem(new Item.Properties().setId(itemKey("raygun"))));
    public static final RegistryObject<Item, Item> MUSIC_DISC_FUSION_FRAGMENT = DEF_REG.register("disc_fragment_fusion", () -> new DiscFragmentItem(new Item.Properties().setId(itemKey("disc_fragment_fusion"))));
    // Music discs - in 1.21+, use jukeboxPlayable component in item properties
    // The jukebox songs are data-driven and defined in data/alexscaves/jukebox_song/
    public static final ResourceKey<JukeboxSong> JUKEBOX_SONG_FUSION = ResourceKey.create(Registries.JUKEBOX_SONG, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "fusion"));
    public static final RegistryObject<Item, Item> MUSIC_DISC_FUSION = DEF_REG.register("music_disc_fusion", () -> new Item(new Item.Properties().setId(itemKey("music_disc_fusion")).stacksTo(1).rarity(getRarityNuclear()).jukeboxPlayable(JUKEBOX_SONG_FUSION)));
    public static final RegistryObject<Item, Item> LANTERNFISH_BUCKET = DEF_REG.register("lanternfish_bucket", () -> new ModFishBucketItem(ACEntityRegistry.LANTERNFISH, () -> Fluids.WATER, new Item.Properties().setId(itemKey("lanternfish_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> LANTERNFISH = DEF_REG.register("lanternfish", () -> new Item(new Item.Properties().setId(itemKey("lanternfish")).food(ACFoods.LANTERNFISH)));
    public static final RegistryObject<Item, Item> COOKED_LANTERNFISH = DEF_REG.register("cooked_lanternfish", () -> new Item(new Item.Properties().setId(itemKey("cooked_lanternfish")).food(ACFoods.LANTERNFISH_COOKED)));
    public static final RegistryObject<Item, Item> TRIPODFISH_BUCKET = DEF_REG.register("tripodfish_bucket", () -> new ModFishBucketItem(ACEntityRegistry.TRIPODFISH, () -> Fluids.WATER, new Item.Properties().setId(itemKey("tripodfish_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> TRIPODFISH = DEF_REG.register("tripodfish", () -> new Item(new Item.Properties().setId(itemKey("tripodfish")).food(ACFoods.TRIPODFISH)));
    public static final RegistryObject<Item, Item> COOKED_TRIPODFISH = DEF_REG.register("cooked_tripodfish", () -> new Item(new Item.Properties().setId(itemKey("cooked_tripodfish")).food(ACFoods.TRIPODFISH_COOKED)));
    public static final RegistryObject<Item, Item> SEA_PIG_BUCKET = DEF_REG.register("sea_pig_bucket", () -> new ModFishBucketItem(ACEntityRegistry.SEA_PIG, () -> Fluids.WATER, new Item.Properties().setId(itemKey("sea_pig_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> SEA_PIG = DEF_REG.register("sea_pig", () -> new Item(new Item.Properties().setId(itemKey("sea_pig")).food(ACFoods.SEA_PIG, ACFoods.SEA_PIG_CONSUMABLE)));
    public static final RegistryObject<Item, Item> MARINE_SNOW = DEF_REG.register("marine_snow", () -> new MarineSnowItem(new Item.Properties().setId(itemKey("marine_snow"))));
    public static final RegistryObject<Item, Item> GOSSAMER_WORM_BUCKET = DEF_REG.register("gossamer_worm_bucket", () -> new ModFishBucketItem(ACEntityRegistry.GOSSAMER_WORM, () -> Fluids.WATER, new Item.Properties().setId(itemKey("gossamer_worm_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> BIOLUMINESSCENCE = DEF_REG.register("bioluminesscence", () -> new Item(new Item.Properties().setId(itemKey("bioluminesscence"))));
    public static final RegistryObject<Item, Item> PEARL = DEF_REG.register("pearl", () -> new Item(new Item.Properties().setId(itemKey("pearl"))));
    public static final RegistryObject<Item, Item> COOKED_MUSSEL = DEF_REG.register("cooked_mussel", () -> new Item(new Item.Properties().setId(itemKey("cooked_mussel")).food(ACFoods.MUSSEL_COOKED)));
    public static final RegistryObject<Item, Item> DEEP_SEA_SUSHI_ROLL = DEF_REG.register("deep_sea_sushi_roll", () -> new Item(new Item.Properties().setId(itemKey("deep_sea_sushi_roll")).food(ACFoods.DEEP_SEA_SUSHI_ROLL)));
    public static final RegistryObject<Item, Item> SEA_GLASS_SHARDS = DEF_REG.register("sea_glass_shards", () -> new Item(new Item.Properties().setId(itemKey("sea_glass_shards"))));
    public static final RegistryObject<Item, Item> SUBMARINE = DEF_REG.register("submarine", () -> new SubmarineItem(new Item.Properties().setId(itemKey("submarine")).stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item, Item> DIVING_HELMET = DEF_REG.register("diving_helmet", () -> new DivingArmorItem(new Item.Properties().setId(itemKey("diving_helmet")), DIVING_SUIT_ARMOR_MATERIAL, ArmorType.HELMET));
    public static final RegistryObject<Item, Item> DIVING_CHESTPLATE = DEF_REG.register("diving_chestplate", () -> new DivingArmorItem(new Item.Properties().setId(itemKey("diving_chestplate")), DIVING_SUIT_ARMOR_MATERIAL, ArmorType.CHESTPLATE));
    public static final RegistryObject<Item, Item> DIVING_LEGGINGS = DEF_REG.register("diving_leggings", () -> new DivingArmorItem(new Item.Properties().setId(itemKey("diving_leggings")), DIVING_SUIT_ARMOR_MATERIAL, ArmorType.LEGGINGS));
    public static final RegistryObject<Item, Item> DIVING_BOOTS = DEF_REG.register("diving_boots", () -> new DivingArmorItem(new Item.Properties().setId(itemKey("diving_boots")), DIVING_SUIT_ARMOR_MATERIAL, ArmorType.BOOTS));
    public static final RegistryObject<Item, Item> FLOATER = DEF_REG.register("floater", () -> new FloaterItem(new Item.Properties().setId(itemKey("floater"))));
    public static final RegistryObject<Item, Item> GAZING_PEARL = DEF_REG.register("gazing_pearl", () -> new GazingPearlItem(new Item.Properties().setId(itemKey("gazing_pearl"))));
    public static final RegistryObject<Item, Item> INK_BOMB = DEF_REG.register("ink_bomb", () -> new InkBombItem(new Item.Properties().setId(itemKey("ink_bomb")), false));
    public static final RegistryObject<Item, Item> GLOW_INK_BOMB = DEF_REG.register("glow_ink_bomb", () -> new InkBombItem(new Item.Properties().setId(itemKey("glow_ink_bomb")), true));
    public static final RegistryObject<Item, Item> MAGIC_CONCH = DEF_REG.register("magic_conch", () -> new MagicConchItem(new Item.Properties().setId(itemKey("magic_conch")).durability(5).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item, Item> SEA_STAFF = DEF_REG.register("sea_staff", () -> new SeaStaffItem(new Item.Properties().setId(itemKey("sea_staff")).durability(850).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item, Item> SEA_STAFF_SPRITE = DEF_REG.register("sea_staff_inventory", () -> new Item(new Item.Properties().setId(itemKey("sea_staff_inventory"))));
    public static final RegistryObject<Item, Item> ORTHOLANCE = DEF_REG.register("ortholance", () -> new OrtholanceItem(new Item.Properties().setId(itemKey("ortholance")).durability(340).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item, Item> ORTHOLANCE_SPRITE = DEF_REG.register("ortholance_inventory", () -> new Item(new Item.Properties().setId(itemKey("ortholance_inventory"))));
    public static final RegistryObject<Item, Item> DEPTH_CHARGE = DEF_REG.register("depth_charge", () -> new ThrownProjectileItem(new Item.Properties().setId(itemKey("depth_charge")), player -> new DepthChargeEntity(player.level(), player), -10.0F, 0.65F, 1.5F));
    public static final RegistryObject<Item, Item> GUARDIAN_POTTERY_SHERD = DEF_REG.register("guardian_pottery_sherd", () -> new Item(new Item.Properties().setId(itemKey("guardian_pottery_sherd"))));
    public static final RegistryObject<Item, Item> HERO_POTTERY_SHERD = DEF_REG.register("hero_pottery_sherd", () -> new Item(new Item.Properties().setId(itemKey("hero_pottery_sherd"))));
    public static final RegistryObject<Item, Item> BIOLUMINESCENT_TORCH = DEF_REG.register("bioluminescent_torch", () -> new StandingAndWallBlockItem(ACBlockRegistry.BIOLUMINESCENT_TORCH.get(), ACBlockRegistry.BIOLUMINESCENT_WALL_TORCH.get(), Direction.DOWN, new Item.Properties().setId(itemKey("bioluminescent_torch"))));
    public static final RegistryObject<Item, Item> GAME_CONTROLLER = DEF_REG.register("game_controller", () -> new Item(new Item.Properties().setId(itemKey("game_controller")).rarity(Rarity.RARE)));
    public static final RegistryObject<Item, Item> STINKY_FISH = DEF_REG.register("stinky_fish", () -> new Item(new Item.Properties().setId(itemKey("stinky_fish")).rarity(Rarity.RARE).food(ACFoods.STINKY_FISH, ACFoods.STINKY_FISH_CONSUMABLE)));
    public static final RegistryObject<Item, Item> IMMORTAL_EMBRYO = DEF_REG.register("immortal_embryo", () -> new Item(new Item.Properties().setId(itemKey("immortal_embryo")).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item, Item> GUANO = DEF_REG.register("guano", () -> new ThrownProjectileItem(new Item.Properties().setId(itemKey("guano")), player -> new GuanoEntity(player.level(), player), 0.0F, 1.0F, 1.0F));
    public static final RegistryObject<Item, Item> MOTH_DUST = DEF_REG.register("moth_dust", () -> new MothDustItem(new Item.Properties().setId(itemKey("moth_dust"))));
    public static final RegistryObject<Item, Item> FERTILIZER = DEF_REG.register("fertilizer", () -> new FertilizerItem(new Item.Properties().setId(itemKey("fertilizer"))));
    public static final RegistryObject<Item, Item> DARK_TATTERS = DEF_REG.register("dark_tatters", () -> new Item(new Item.Properties().setId(itemKey("dark_tatters"))));
    public static final RegistryObject<Item, Item> OCCULT_GEM = DEF_REG.register("occult_gem", () -> new OccultGemItem(new Item.Properties().setId(itemKey("occult_gem"))));
    public static final RegistryObject<Item, Item> TOTEM_OF_POSSESSION = DEF_REG.register("totem_of_possession", () -> new TotemOfPossessionItem(new Item.Properties().setId(itemKey("totem_of_possession"))));
    public static final RegistryObject<Item, Item> DESOLATE_DAGGER = DEF_REG.register("desolate_dagger", () -> new DesolateDaggerItem(new Item.Properties().setId(itemKey("desolate_dagger"))));
    public static final RegistryObject<Item, Item> CORRODENT_TEETH = DEF_REG.register("corrodent_teeth", () -> new Item(new Item.Properties().setId(itemKey("corrodent_teeth"))));
    public static final RegistryObject<Item, Item> BURROWING_ARROW = DEF_REG.register("burrowing_arrow", () -> new BurrowingArrowItem(new Item.Properties().setId(itemKey("burrowing_arrow"))));
    public static final RegistryObject<Item, Item> VESPER_WING = DEF_REG.register("vesper_wing", () -> new Item(new Item.Properties().setId(itemKey("vesper_wing")).food(ACFoods.VESPER_WING, ACFoods.VESPER_WING_CONSUMABLE)));
    public static final RegistryObject<Item, Item> VESPER_STEW = DEF_REG.register("vesper_stew", () -> new Item(new Item.Properties().setId(itemKey("vesper_stew")).food(ACFoods.VESPER_SOUP, ACFoods.VESPER_SOUP_CONSUMABLE).usingConvertsTo(Items.BOWL).stacksTo(1)));
    public static final RegistryObject<Item, Item> PURE_DARKNESS = DEF_REG.register("pure_darkness", () -> new Item(new Item.Properties().setId(itemKey("pure_darkness")).rarity(getRarityDemonic())));
    public static final RegistryObject<Item, Item> SHADOW_SILK = DEF_REG.register("shadow_silk", () -> new Item(new Item.Properties().setId(itemKey("shadow_silk"))));
    public static final RegistryObject<Item, Item> HOOD_OF_DARKNESS = DEF_REG.register("hood_of_darkness", () -> new DarknessArmorItem(new Item.Properties().setId(itemKey("hood_of_darkness")), DARKNESS_ARMOR_MATERIAL, ArmorType.HELMET));
    public static final RegistryObject<Item, Item> CLOAK_OF_DARKNESS = DEF_REG.register("cloak_of_darkness", () -> new DarknessArmorItem(new Item.Properties().setId(itemKey("cloak_of_darkness")), DARKNESS_ARMOR_MATERIAL, ArmorType.CHESTPLATE));
    public static final RegistryObject<Item, Item> DARKENED_APPLE = DEF_REG.register("darkened_apple", () -> new DarkenedAppleItem(new Item.Properties().setId(itemKey("darkened_apple"))));
    public static final RegistryObject<Item, Item> DREADBOW = DEF_REG.register("dreadbow", () -> new DreadbowItem(new Item.Properties().setId(itemKey("dreadbow"))));
    public static final RegistryObject<Item, Item> DREADBOW_SPRITE = DEF_REG.register("dreadbow_inventory", () -> new Item(new Item.Properties().setId(itemKey("dreadbow_inventory"))));
    public static final RegistryObject<Item, Item> DREADBOW_PULLING_0_SPRITE = DEF_REG.register("dreadbow_pulling_0_inventory", () -> new Item(new Item.Properties().setId(itemKey("dreadbow_pulling_0_inventory"))));
    public static final RegistryObject<Item, Item> DREADBOW_PULLING_1_SPRITE = DEF_REG.register("dreadbow_pulling_1_inventory", () -> new Item(new Item.Properties().setId(itemKey("dreadbow_pulling_1_inventory"))));
    public static final RegistryObject<Item, Item> DREADBOW_PULLING_2_SPRITE = DEF_REG.register("dreadbow_pulling_2_inventory", () -> new Item(new Item.Properties().setId(itemKey("dreadbow_pulling_2_inventory"))));
    public static final RegistryObject<Item, Item> THORNWOOD_DOOR = DEF_REG.register("thornwood_door", () -> new DoubleHighBlockItem(ACBlockRegistry.THORNWOOD_DOOR.get(), (new Item.Properties().useBlockDescriptionPrefix().setId(itemKey("thornwood_door")))));
    public static final RegistryObject<Item, Item> THORNWOOD_SIGN = DEF_REG.register("thornwood_sign", () -> new SignItem(ACBlockRegistry.THORNWOOD_SIGN.get(), ACBlockRegistry.THORNWOOD_WALL_SIGN.get(), (new Item.Properties().useBlockDescriptionPrefix().setId(itemKey("thornwood_sign"))).stacksTo(16)));
    public static final RegistryObject<Item, Item> THORNWOOD_HANGING_SIGN = DEF_REG.register("thornwood_hanging_sign", () -> new HangingSignItem(ACBlockRegistry.THORNWOOD_HANGING_SIGN.get(), ACBlockRegistry.THORNWOOD_WALL_HANGING_SIGN.get(), (new Item.Properties().useBlockDescriptionPrefix().setId(itemKey("thornwood_hanging_sign"))).stacksTo(16)));
    public static final RegistryObject<Item, Item> THORNWOOD_BOAT = DEF_REG.register("thornwood_boat", () -> new CaveBoatItem(false, AlexsCavesBoat.Type.THORNWOOD, new Item.Properties().setId(itemKey("thornwood_boat")).stacksTo(1)));
    public static final RegistryObject<Item, Item> THORNWOOD_CHEST_BOAT = DEF_REG.register("thornwood_chest_boat", () -> new CaveBoatItem(true, AlexsCavesBoat.Type.THORNWOOD, new Item.Properties().setId(itemKey("thornwood_chest_boat")).stacksTo(1)));
    public static final RegistryObject<Item, Item> PURPLE_SODA_BUCKET = DEF_REG.register("purple_soda_bucket", () -> new BucketItem(ACFluidRegistry.PURPLE_SODA_FLUID_SOURCE.get(), new Item.Properties().setId(itemKey("purple_soda_bucket")).craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item, Item> PURPLE_SODA_BOTTLE = DEF_REG.register("purple_soda_bottle", () -> new DrinkableBottledItem(new Item.Properties().setId(itemKey("purple_soda_bottle")).stacksTo(16).food(ACFoods.PURPLE_SODA_BOTTLE, ACFoods.PURPLE_SODA_BOTTLE_CONSUMABLE)));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_RED_BUCKET = DEF_REG.register("sweetish_fish_red_bucket", () -> new SweetishFishBucketItem(new Item.Properties().setId(itemKey("sweetish_fish_red_bucket")), GummyColors.RED));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_GREEN_BUCKET = DEF_REG.register("sweetish_fish_green_bucket", () -> new SweetishFishBucketItem(new Item.Properties().setId(itemKey("sweetish_fish_green_bucket")), GummyColors.GREEN));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_BLUE_BUCKET = DEF_REG.register("sweetish_fish_blue_bucket", () -> new SweetishFishBucketItem(new Item.Properties().setId(itemKey("sweetish_fish_blue_bucket")), GummyColors.BLUE));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_YELLOW_BUCKET = DEF_REG.register("sweetish_fish_yellow_bucket", () -> new SweetishFishBucketItem(new Item.Properties().setId(itemKey("sweetish_fish_yellow_bucket")), GummyColors.YELLOW));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_PINK_BUCKET = DEF_REG.register("sweetish_fish_pink_bucket", () -> new SweetishFishBucketItem(new Item.Properties().setId(itemKey("sweetish_fish_pink_bucket")), GummyColors.PINK));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_RED = DEF_REG.register("sweetish_fish_red", () -> new Item(new Item.Properties().setId(itemKey("sweetish_fish_red")).food(ACFoods.SWEETISH_FISH, ACFoods.SWEETISH_FISH_CONSUMABLE)));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_GREEN = DEF_REG.register("sweetish_fish_green", () -> new Item(new Item.Properties().setId(itemKey("sweetish_fish_green")).food(ACFoods.SWEETISH_FISH, ACFoods.SWEETISH_FISH_CONSUMABLE)));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_BLUE = DEF_REG.register("sweetish_fish_blue", () -> new Item(new Item.Properties().setId(itemKey("sweetish_fish_blue")).food(ACFoods.SWEETISH_FISH, ACFoods.SWEETISH_FISH_CONSUMABLE)));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_YELLOW = DEF_REG.register("sweetish_fish_yellow", () -> new Item(new Item.Properties().setId(itemKey("sweetish_fish_yellow")).food(ACFoods.SWEETISH_FISH, ACFoods.SWEETISH_FISH_CONSUMABLE)));
    public static final RegistryObject<Item, Item> SWEETISH_FISH_PINK = DEF_REG.register("sweetish_fish_pink", () -> new Item(new Item.Properties().setId(itemKey("sweetish_fish_pink")).food(ACFoods.SWEETISH_FISH, ACFoods.SWEETISH_FISH_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GELATIN_RED = DEF_REG.register("gelatin_red", () -> new Item(new Item.Properties().setId(itemKey("gelatin_red")).food(ACFoods.GELATIN, ACFoods.GELATIN_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GELATIN_GREEN = DEF_REG.register("gelatin_green", () -> new Item(new Item.Properties().setId(itemKey("gelatin_green")).food(ACFoods.GELATIN, ACFoods.GELATIN_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GELATIN_BLUE = DEF_REG.register("gelatin_blue", () -> new Item(new Item.Properties().setId(itemKey("gelatin_blue")).food(ACFoods.GELATIN, ACFoods.GELATIN_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GELATIN_YELLOW = DEF_REG.register("gelatin_yellow", () -> new Item(new Item.Properties().setId(itemKey("gelatin_yellow")).food(ACFoods.GELATIN, ACFoods.GELATIN_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GELATIN_PINK = DEF_REG.register("gelatin_pink", () -> new Item(new Item.Properties().setId(itemKey("gelatin_pink")).food(ACFoods.GELATIN, ACFoods.GELATIN_CONSUMABLE)));
    public static final RegistryObject<Item, Item> HOT_CHOCOLATE_BOTTLE = DEF_REG.register("hot_chocolate_bottle", () -> new HotChocolateBottleItem(new Item.Properties().setId(itemKey("hot_chocolate_bottle"))));
    public static final RegistryObject<Item, Item> VANILLA_ICE_CREAM_SCOOP = DEF_REG.register("vanilla_ice_cream_scoop", () -> new ThrownProjectileItem(new Item.Properties().setId(itemKey("vanilla_ice_cream_scoop")), player -> new ThrownIceCreamScoopEntity(player.level(), player), -10.0F, 1.0F, 0.2F));
    public static final RegistryObject<Item, Item> CHOCOLATE_ICE_CREAM_SCOOP = DEF_REG.register("chocolate_ice_cream_scoop", () -> new ThrownProjectileItem(new Item.Properties().setId(itemKey("chocolate_ice_cream_scoop")), player -> new ThrownIceCreamScoopEntity(player.level(), player), -10.0F, 1.0F, 0.2F));
    public static final RegistryObject<Item, Item> SWEETBERRY_ICE_CREAM_SCOOP = DEF_REG.register("sweetberry_ice_cream_scoop", () -> new ThrownProjectileItem(new Item.Properties().setId(itemKey("sweetberry_ice_cream_scoop")), player -> new ThrownIceCreamScoopEntity(player.level(), player), -10.0F, 1.0F, 0.2F));
    public static final RegistryObject<Item, Item> SUNDAE = DEF_REG.register("sundae", () -> new Item(new Item.Properties().setId(itemKey("sundae")).food(ACFoods.SUNDAE, ACFoods.SUNDAE_CONSUMABLE).usingConvertsTo(Items.BOWL).rarity(getRaritySweet()).stacksTo(1)));
    public static final RegistryObject<Item, Item> SHARPENED_CANDY_CANE = DEF_REG.register("sharpened_candy_cane", () -> new SharpenedCandyCaneItem(new Item.Properties().setId(itemKey("sharpened_candy_cane")).food(ACFoods.CANDY_CANE, ACFoods.CANDY_CANE_CONSUMABLE)));
    public static final RegistryObject<Item, Item> PEPPERMINT_POWDER = DEF_REG.register("peppermint_powder", () -> new Item(new Item.Properties().setId(itemKey("peppermint_powder")).food(ACFoods.PEPPERMINT_POWDER, ACFoods.PEPPERMINT_POWDER_CONSUMABLE)));
    public static final RegistryObject<Item, Item> RAINBOUNCE_BOOTS = DEF_REG.register("rainbounce_boots", () -> new RainbounceBootsItem(new Item.Properties().setId(itemKey("rainbounce_boots")), RAINBOUNCE_ARMOR_MATERIAL));
    public static final RegistryObject<Item, Item> GUMBALL_PILE = DEF_REG.register("gumball_pile", () -> new Item(new Item.Properties().setId(itemKey("gumball_pile")).food(ACFoods.GUMBALL_PILE, ACFoods.GUMBALL_PILE_CONSUMABLE)));
    public static final RegistryObject<Item, Item> SHOT_GUM = DEF_REG.register("shot_gum", () -> new ShotGumItem(new Item.Properties().setId(itemKey("shot_gum"))));
    public static final RegistryObject<Item, Item> CARAMEL = DEF_REG.register("caramel", () -> new Item(new Item.Properties().setId(itemKey("caramel")).food(ACFoods.CARAMEL, ACFoods.CARAMEL_CONSUMABLE)));
    public static final RegistryObject<Item, Item> CARAMEL_APPLE = DEF_REG.register("caramel_apple", () -> new Item(new Item.Properties().setId(itemKey("caramel_apple")).food(ACFoods.CARAMEL_APPLE, ACFoods.CARAMEL_APPLE_CONSUMABLE)));
    public static final RegistryObject<Item, Item> CANDY_CANE_HOOK = DEF_REG.register("candy_cane_hook", () -> new CandyCaneHookItem(new Item.Properties().setId(itemKey("candy_cane_hook"))));
    public static final RegistryObject<Item, Item> SWEET_TOOTH = DEF_REG.register("sweet_tooth", () -> new Item(new Item.Properties().setId(itemKey("sweet_tooth")).rarity(getRaritySweet())));
    public static final RegistryObject<Item, Item> RADIANT_ESSENCE = DEF_REG.register("radiant_essence", () -> new RadiantEssenceItem(new Item.Properties().setId(itemKey("radiant_essence"))));
    public static final RegistryObject<Item, Item> LICOWITCH_RADIANT_ESSENCE = DEF_REG.register("licowitch_radiant_essence", () -> new RadiantEssenceItem(new Item.Properties().setId(itemKey("licowitch_radiant_essence"))));
    public static final RegistryObject<Item, Item> SACK_OF_SATING = DEF_REG.register("sack_of_sating", () -> new SackOfSatingItem(new Item.Properties().setId(itemKey("sack_of_sating"))));
    public static final RegistryObject<Item, Item> SUGAR_STAFF = DEF_REG.register("sugar_staff", () -> new SugarStaffItem(new Item.Properties().setId(itemKey("sugar_staff")).durability(100).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item, Item> SUGAR_STAFF_SPRITE = DEF_REG.register("sugar_staff_inventory", () -> new Item(new Item.Properties().setId(itemKey("sugar_staff_inventory"))));
    public static final RegistryObject<Item, Item> GINGERBREAD_CRUMBS = DEF_REG.register("gingerbread_crumbs", () -> new Item(new Item.Properties().setId(itemKey("gingerbread_crumbs")).food(ACFoods.GINGERBREAD_CRUMBS, ACFoods.GINGERBREAD_CRUMBS_CONSUMABLE)));
    public static final RegistryObject<Item, Item> GINGERBREAD_HELMET = DEF_REG.register("gingerbread_helmet", () -> new GingerbreadArmorItem(new Item.Properties().setId(itemKey("gingerbread_helmet")), GINGERBREAD_ARMOR_MATERIAL, ArmorType.HELMET));
    public static final RegistryObject<Item, Item> GINGERBREAD_CHESTPLATE = DEF_REG.register("gingerbread_chestplate", () -> new GingerbreadArmorItem(new Item.Properties().setId(itemKey("gingerbread_chestplate")), GINGERBREAD_ARMOR_MATERIAL, ArmorType.CHESTPLATE));
    public static final RegistryObject<Item, Item> GINGERBREAD_LEGGINGS = DEF_REG.register("gingerbread_leggings", () -> new GingerbreadArmorItem(new Item.Properties().setId(itemKey("gingerbread_leggings")), GINGERBREAD_ARMOR_MATERIAL, ArmorType.LEGGINGS));
    public static final RegistryObject<Item, Item> GINGERBREAD_BOOTS = DEF_REG.register("gingerbread_boots", () -> new GingerbreadArmorItem(new Item.Properties().setId(itemKey("gingerbread_boots")), GINGERBREAD_ARMOR_MATERIAL, ArmorType.BOOTS));
    public static final RegistryObject<Item, Item> PURPLE_SODA_BOTTLE_ROCKET = DEF_REG.register("purple_soda_bottle_rocket", () -> new SodaBottleRocketItem(new Item.Properties().setId(itemKey("purple_soda_bottle_rocket"))));
    public static final RegistryObject<Item, Item> FROSTMINT_SPEAR = DEF_REG.register("frostmint_spear", () -> new FrostmintSpearItem(new Item.Properties().setId(itemKey("frostmint_spear")).stacksTo(16)));
    public static final RegistryObject<Item, Item> FROSTMINT_SPEAR_SPRITE = DEF_REG.register("frostmint_spear_inventory", () -> new Item(new Item.Properties().setId(itemKey("frostmint_spear_inventory"))));
    public static final RegistryObject<Item, Item> MUSIC_DISC_TASTY_FRAGMENT = DEF_REG.register("disc_fragment_tasty", () -> new DiscFragmentItem(new Item.Properties().setId(itemKey("disc_fragment_tasty"))));
    public static final ResourceKey<JukeboxSong> JUKEBOX_SONG_TASTY = ResourceKey.create(Registries.JUKEBOX_SONG, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "tasty"));
    public static final RegistryObject<Item, Item> MUSIC_DISC_TASTY = DEF_REG.register("music_disc_tasty", () -> new Item(new Item.Properties().setId(itemKey("music_disc_tasty")).stacksTo(1).rarity(getRaritySweet()).jukeboxPlayable(JUKEBOX_SONG_TASTY)));
    public static final RegistryObject<Item, Item> ALEX_MEAL = DEF_REG.register("alex_meal", () -> new AlexMealItem(new Item.Properties().setId(itemKey("alex_meal"))));
    public static final RegistryObject<Item, Item> BIOME_TREAT = DEF_REG.register("biome_treat", () -> new BiomeTreatItem(new Item.Properties().setId(itemKey("biome_treat"))));
    public static final RegistryObject<Item, Item> JELLY_BEAN = DEF_REG.register("jelly_bean", () -> new JellyBeanItem(new Item.Properties().setId(itemKey("jelly_bean"))));

    static {
        spawnEgg("teletor", ACEntityRegistry.TELETOR, 0X433B4A, 0X0060EF, ACBiomeRegistry.MAGNETIC_CAVES);
        spawnEgg("magnetron", ACEntityRegistry.MAGNETRON, 0XFF002A, 0X203070, ACBiomeRegistry.MAGNETIC_CAVES);
        spawnEgg("boundroid", ACEntityRegistry.BOUNDROID, 0XBB1919, 0XFFFFFF, ACBiomeRegistry.MAGNETIC_CAVES);
        spawnEgg("ferrouslime", ACEntityRegistry.FERROUSLIME, 0X26272D, 0X53556C, ACBiomeRegistry.MAGNETIC_CAVES);
        spawnEgg("notor", ACEntityRegistry.NOTOR, 0X5F5369, 0XC6C6C6, ACBiomeRegistry.MAGNETIC_CAVES);
        spawnEgg("subterranodon", ACEntityRegistry.SUBTERRANODON, 0X00B1B2, 0XFFF11C, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("vallumraptor", ACEntityRegistry.VALLUMRAPTOR, 0X22389A, 0XEEE5AB, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("grottoceratops", ACEntityRegistry.GROTTOCERATOPS, 0XAC3B03, 0XD39B4E, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("trilocaris", ACEntityRegistry.TRILOCARIS, 0X713E0D, 0X8B2010, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("tremorsaurus", ACEntityRegistry.TREMORSAURUS, 0X53780E, 0XDFA211, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("relicheirus", ACEntityRegistry.RELICHEIRUS, 0X6AE4F9, 0X5B2152, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("luxtructosaurus", ACEntityRegistry.LUXTRUCTOSAURUS, 0X1F0E15, 0XB30C03, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("atlatitan", ACEntityRegistry.ATLATITAN, 0XB67000, 0XBFBAA4, ACBiomeRegistry.PRIMORDIAL_CAVES);
        spawnEgg("nucleeper", ACEntityRegistry.NUCLEEPER, 0X95A1A5, 0X00FF00, ACBiomeRegistry.TOXIC_CAVES);
        spawnEgg("radgill", ACEntityRegistry.RADGILL, 0X43302C, 0XE8E400, ACBiomeRegistry.TOXIC_CAVES);
        spawnEgg("brainiac", ACEntityRegistry.BRAINIAC, 0X3E5136, 0XE87C9E, ACBiomeRegistry.TOXIC_CAVES);
        spawnEgg("gammaroach", ACEntityRegistry.GAMMAROACH, 0X56682A, 0X2A2B19, ACBiomeRegistry.TOXIC_CAVES);
        spawnEgg("raycat", ACEntityRegistry.RAYCAT, 0X67FF00, 0X030A00, ACBiomeRegistry.TOXIC_CAVES);
        spawnEgg("tremorzilla", ACEntityRegistry.TREMORZILLA, 0X574D2F, 0X8CFF08, ACBiomeRegistry.TOXIC_CAVES);
        spawnEgg("lanternfish", ACEntityRegistry.LANTERNFISH, 0X182538, 0XECA500, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("sea_pig", ACEntityRegistry.SEA_PIG, 0XFFA3B9, 0XF88672, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("hullbreaker", ACEntityRegistry.HULLBREAKER, 0X182538, 0X76FFFD, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("gossamer_worm", ACEntityRegistry.GOSSAMER_WORM, 0XC8F1FF, 0X96DEF6, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("tripodfish", ACEntityRegistry.TRIPODFISH, 0X34529D, 0X81A1CF, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("deep_one", ACEntityRegistry.DEEP_ONE, 0X0D2547, 0X0A843B, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("deep_one_knight", ACEntityRegistry.DEEP_ONE_KNIGHT, 0X472C3B, 0XD4CCC3, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("deep_one_mage", ACEntityRegistry.DEEP_ONE_MAGE, 0X96DEF6, 0XD1FF00, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("mine_guardian", ACEntityRegistry.MINE_GUARDIAN, 0X404253, 0XE62008, ACBiomeRegistry.ABYSSAL_CHASM);
        spawnEgg("gloomoth", ACEntityRegistry.GLOOMOTH, 0X5E463D, 0XEBD3BE, ACBiomeRegistry.FORLORN_HOLLOWS);
        spawnEgg("underzealot", ACEntityRegistry.UNDERZEALOT, 0X291C17, 0XF27C68, ACBiomeRegistry.FORLORN_HOLLOWS);
        spawnEgg("watcher", ACEntityRegistry.WATCHER, 0X291C17, 0XEC1900, ACBiomeRegistry.FORLORN_HOLLOWS);
        spawnEgg("corrodent", ACEntityRegistry.CORRODENT, 0X351A14, 0X593B33, ACBiomeRegistry.FORLORN_HOLLOWS);
        spawnEgg("vesper", ACEntityRegistry.VESPER, 0X884E2A, 0XA54A6B, ACBiomeRegistry.FORLORN_HOLLOWS);
        spawnEgg("forsaken", ACEntityRegistry.FORSAKEN, 0X000000, 0X110909, ACBiomeRegistry.FORLORN_HOLLOWS);
        spawnEgg("sweetish_fish", ACEntityRegistry.SWEETISH_FISH, 0XE9132C, 0XFF364D, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("caniac", ACEntityRegistry.CANIAC, 0XF9F0FF, 0XFF3F56, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("gumbeeper", ACEntityRegistry.GUMBEEPER, 0XFF2B44, 0XE7BAFF, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("candicorn", ACEntityRegistry.CANDICORN, 0XE86B00, 0XFFEF57, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("gum_worm", ACEntityRegistry.GUM_WORM, 0X92FFD9, 0XFFA1DC, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("caramel_cube", ACEntityRegistry.CARAMEL_CUBE, 0XCC8015, 0XB86A0D, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("gummy_bear", ACEntityRegistry.GUMMY_BEAR, 0XFF463F, 0XFDA09E, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("licowitch", ACEntityRegistry.LICOWITCH, 0X681182, 0XFF6CD7, ACBiomeRegistry.CANDY_CAVITY);
        spawnEgg("gingerbread_man", ACEntityRegistry.GINGERBREAD_MAN, 0XBB581D, 0XFFFFFF, ACBiomeRegistry.CANDY_CAVITY);
    }

    private static void spawnEgg(String entityName, Supplier<? extends EntityType<? extends Mob>> type, int color1, int color2, ResourceKey<Biome> biomeTab) {
        // In 26.2 spawn egg colours are data-driven; the entity type is stored via Item.Properties#spawnEgg.
        final String eggName = "spawn_egg_" + entityName;
        RegistryObject<Item, Item> item = DEF_REG.register(eggName, () -> new SpawnEggItem(new Item.Properties().setId(itemKey(eggName)).spawnEgg(type.get())));
        creativeTabSpawnEggMap.put(item, biomeTab);
    }

    public static void setup() {
        // Armor repair ingredients are now data-driven via the repairs_<name>_armor item tag (see ACArmorMaterial).
        DispenserBlock.registerBehavior(SEEKING_ARROW.get(), new ACProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack itemStack) {
                AbstractArrow abstractarrow = new SeekingArrowEntity(level, position.x(), position.y(), position.z());
                abstractarrow.pickup = AbstractArrow.Pickup.ALLOWED;
                return abstractarrow;
            }
        });
        DispenserBlock.registerBehavior(GALENA_GAUNTLET.get(), EquipmentDispenseItemBehavior.INSTANCE);
        DispenserBlock.registerBehavior(TRILOCARIS_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(ACID_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(RADGILL_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(CINDER_BRICK.get(), new ACProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack itemStack) {
                return new CinderBrickEntity(level, position.x(), position.y(), position.z());
            }
        });
        DispenserBlock.registerBehavior(LANTERNFISH_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(TRIPODFISH_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(SEA_PIG_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(GOSSAMER_WORM_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(INK_BOMB.get(), new ACProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack itemStack) {
                return new InkBombEntity(level, position.x(), position.y(), position.z());
            }
        });
        DispenserBlock.registerBehavior(GLOW_INK_BOMB.get(), new ACProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack itemStack) {
                InkBombEntity inkBombEntity = new InkBombEntity(level, position.x(), position.y(), position.z());
                inkBombEntity.setGlowingBomb(true);
                inkBombEntity.setItem(itemStack);
                return inkBombEntity;
            }
        });
        DispenserBlock.registerBehavior(GUANO.get(), new ACProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack itemStack) {
                return new GuanoEntity(level, position.x(), position.y(), position.z());
            }
        });
        DispenserBlock.registerBehavior(BURROWING_ARROW.get(), new ACProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack itemStack) {
                AbstractArrow abstractarrow = new BurrowingArrowEntity(level, position.x(), position.y(), position.z());
                abstractarrow.pickup = AbstractArrow.Pickup.ALLOWED;
                return abstractarrow;
            }
        });
        DispenserBlock.registerBehavior(ACBlockRegistry.NUCLEAR_BOMB.get(), new DefaultDispenseItemBehavior() {
            protected ItemStack execute(BlockSource blockSource, ItemStack itemStack) {
                Level level = blockSource.level();
                BlockPos blockpos = blockSource.pos().relative(blockSource.state().getValue(DispenserBlock.FACING));
                NuclearBombEntity nuclearBomb = new NuclearBombEntity(level, (double)blockpos.getX() + 0.5D, (double)blockpos.getY(), (double)blockpos.getZ() + 0.5D);
                level.addFreshEntity(nuclearBomb);
                level.playSound((Player)null, nuclearBomb.getX(), nuclearBomb.getY(), nuclearBomb.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent((Entity)null, GameEvent.ENTITY_PLACE, blockpos);
                itemStack.shrink(1);
                return itemStack;
            }
        });
        DispenserBlock.registerBehavior(PURPLE_SODA_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(SWEETISH_FISH_RED_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(SWEETISH_FISH_GREEN_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(SWEETISH_FISH_BLUE_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(SWEETISH_FISH_YELLOW_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        DispenserBlock.registerBehavior(SWEETISH_FISH_PINK_BUCKET.get(), new FluidContainerDispenseItemBehavior());
        // The cave book can be laid on a lectern: the item is in the minecraft:lectern_books tag, LecternBlockMixin
        // opens the book's own screen there, and these are the binding/page colours LecternRendererMixin draws it in.
        LecternBooks.put(CAVE_BOOK.getId(), new LecternBooks.BookData(0X81301C, 0XFDF8EC));
        // Compostables are now registered via data map: data/neoforge/data_maps/item/compostables.json

    }

    public static List<RegistryObject<Item, Item>> getSpawnEggsForTab(ResourceKey<Biome> tabName) {
        List<RegistryObject<Item, Item>> list = new ArrayList<>();
        for (Map.Entry<RegistryObject<Item, ? extends Item>, ResourceKey<Biome>> entry : creativeTabSpawnEggMap.entrySet()) {
            if (entry.getValue().equals(tabName)) {
                list.add((RegistryObject<Item, Item>) entry.getKey());
            }
        }
        return list;
    }

    public static Item getSpawnEggFor(EntityType type) {
        for (Map.Entry<RegistryObject<Item, ? extends Item>, ResourceKey<Biome>> entry : creativeTabSpawnEggMap.entrySet()) {
            Item item = entry.getKey().get();
            if (item instanceof SpawnEggItem && SpawnEggItem.getType(item.getDefaultInstance()) == type) {
                return item;
            }
        }
        return Items.AIR;
    }
}
