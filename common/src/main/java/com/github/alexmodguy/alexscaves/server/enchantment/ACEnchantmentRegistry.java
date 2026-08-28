package com.github.alexmodguy.alexscaves.server.enchantment;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import java.util.List;
import java.util.Optional;

/**
 * Enchantments are now data-driven in NeoForge 1.21.
 * Custom enchantments must be defined in JSON files under:
 * data/alexscaves/enchantment/
 * 
 * The actual enchantment definitions should be placed in:
 * src/main/resources/data/alexscaves/enchantment/*.json
 * 
 * Enchantment behavior that requires custom code should be handled via:
 * - minecraft:post_attack effect component (for attack-related effects)
 * - minecraft:tick effect component (for tick-based effects)
 * - minecraft:attributes effect component (for attribute modifiers)
 * - Or by checking for enchantment presence in existing code and applying effects manually
 */
public class ACEnchantmentRegistry {
    
    // ===== Galena Gauntlet Enchantments =====
    public static final ResourceKey<Enchantment> FIELD_EXTENSION = createKey("field_extension");
    public static final ResourceKey<Enchantment> CRYSTALLIZATION = createKey("crystallization");
    public static final ResourceKey<Enchantment> FERROUS_HASTE = createKey("ferrous_haste");
    
    // ===== Resistor Shield Enchantments =====
    public static final ResourceKey<Enchantment> ARROW_INDUCTING = createKey("arrow_inducting");
    public static final ResourceKey<Enchantment> HEAVY_SLAM = createKey("heavy_slam");
    
    // ===== Primitive Club Enchantments =====
    public static final ResourceKey<Enchantment> SWIFTWOOD = createKey("swiftwood");
    public static final ResourceKey<Enchantment> BONKING = createKey("bonking");
    public static final ResourceKey<Enchantment> DAZING_SWEEP = createKey("dazing_sweep");
    
    // ===== Extinction Spear Enchantments =====
    public static final ResourceKey<Enchantment> PLUMMETING_FLIGHT = createKey("plummeting_flight");
    public static final ResourceKey<Enchantment> HERD_PHALANX = createKey("herd_phalanx");
    public static final ResourceKey<Enchantment> CHOMPING_SPIRIT = createKey("chomping_spirit");
    
    // ===== Raygun Enchantments =====
    public static final ResourceKey<Enchantment> ENERGY_EFFICIENCY = createKey("energy_efficiency");
    public static final ResourceKey<Enchantment> SOLAR = createKey("solar");
    public static final ResourceKey<Enchantment> X_RAY = createKey("x_ray");
    public static final ResourceKey<Enchantment> GAMMA_RAY = createKey("gamma_ray");
    
    // ===== Ortholance Enchantments =====
    public static final ResourceKey<Enchantment> SECOND_WAVE = createKey("second_wave");
    public static final ResourceKey<Enchantment> FLINGING = createKey("flinging");
    public static final ResourceKey<Enchantment> SEA_SWING = createKey("sea_swing");
    public static final ResourceKey<Enchantment> TSUNAMI = createKey("tsunami");
    
    // ===== Magic Conch Enchantments =====
    public static final ResourceKey<Enchantment> CHARTING_CALL = createKey("charting_call");
    public static final ResourceKey<Enchantment> LASTING_MORALE = createKey("lasting_morale");
    public static final ResourceKey<Enchantment> TAXING_BELLOW = createKey("taxing_bellow");
    
    // ===== Sea Staff Enchantments =====
    public static final ResourceKey<Enchantment> ENVELOPING_BUBBLE = createKey("enveloping_bubble");
    public static final ResourceKey<Enchantment> BOUNCING_BOLT = createKey("bouncing_bolt");
    public static final ResourceKey<Enchantment> SEAPAIRING = createKey("seapairing");
    public static final ResourceKey<Enchantment> TRIPLE_SPLASH = createKey("triple_splash");
    public static final ResourceKey<Enchantment> SOAK_SEEKING = createKey("soak_seeking");
    
    // ===== Totem of Possession Enchantments =====
    public static final ResourceKey<Enchantment> DETONATING_DEATH = createKey("detonating_death");
    public static final ResourceKey<Enchantment> RAPID_POSSESSION = createKey("rapid_possession");
    public static final ResourceKey<Enchantment> SIGHTLESS = createKey("sightless");
    public static final ResourceKey<Enchantment> ASTRAL_TRANSFERRING = createKey("astral_transferring");
    
    // ===== Desolate Dagger Enchantments =====
    public static final ResourceKey<Enchantment> IMPENDING_STAB = createKey("impending_stab");
    public static final ResourceKey<Enchantment> SATED_BLADE = createKey("sated_blade");
    public static final ResourceKey<Enchantment> DOUBLE_STAB = createKey("double_stab");
    
    // ===== Dreadbow Enchantments =====
    public static final ResourceKey<Enchantment> PRECISE_VOLLEY = createKey("precise_volley");
    public static final ResourceKey<Enchantment> DARK_NOCK = createKey("dark_nock");
    public static final ResourceKey<Enchantment> RELENTLESS_DARKNESS = createKey("relentless_darkness");
    public static final ResourceKey<Enchantment> TWILIGHT_PERFECTION = createKey("twilight_perfection");
    public static final ResourceKey<Enchantment> SHADED_RESPITE = createKey("shaded_respite");
    
    // ===== Shot Gum Enchantments =====
    public static final ResourceKey<Enchantment> TARGETED_RICOCHET = createKey("targeted_ricochet");
    public static final ResourceKey<Enchantment> TRIPLE_SPLIT = createKey("triple_split");
    public static final ResourceKey<Enchantment> BOUNCY_BALL = createKey("bouncy_ball");
    public static final ResourceKey<Enchantment> EXPLOSIVE_FLAVOR = createKey("explosive_flavor");
    
    // ===== Candy Cane Hook Enchantments =====
    public static final ResourceKey<Enchantment> FAR_FLUNG = createKey("far_flung");
    public static final ResourceKey<Enchantment> SHARP_CANE = createKey("sharp_cane");
    public static final ResourceKey<Enchantment> STRAIGHT_HOOK = createKey("straight_hook");
    
    // ===== Sugar Staff Enchantments =====
    public static final ResourceKey<Enchantment> SPELL_LASTING = createKey("spell_lasting");
    public static final ResourceKey<Enchantment> PEPPERMINT_PUNTING = createKey("peppermint_punting");
    public static final ResourceKey<Enchantment> HUMUNGOUS_HEX = createKey("humungous_hex");
    public static final ResourceKey<Enchantment> MULTIPLE_MINT = createKey("multiple_mint");
    public static final ResourceKey<Enchantment> SEEKCANDY = createKey("seekcandy");
    
    // ===== Creative-tab groupings =====
    // 1.20.1 grouped these with an EnchantmentCategory per weapon, which also drove the enchanted books each
    // creative tab listed. Categories are gone in 26.2 (an enchantment's applicability is the supported_items
    // item tag in its JSON), so the grouping the tabs need is stated here instead, in the same 14 buckets.
    public static final List<ResourceKey<Enchantment>> GALENA_GAUNTLET = List.of(FIELD_EXTENSION, CRYSTALLIZATION, FERROUS_HASTE);
    public static final List<ResourceKey<Enchantment>> RESISTOR_SHIELD = List.of(ARROW_INDUCTING, HEAVY_SLAM);
    public static final List<ResourceKey<Enchantment>> PRIMITIVE_CLUB = List.of(SWIFTWOOD, BONKING, DAZING_SWEEP);
    public static final List<ResourceKey<Enchantment>> EXTINCTION_SPEAR = List.of(PLUMMETING_FLIGHT, HERD_PHALANX, CHOMPING_SPIRIT);
    public static final List<ResourceKey<Enchantment>> RAYGUN = List.of(ENERGY_EFFICIENCY, SOLAR, X_RAY, GAMMA_RAY);
    public static final List<ResourceKey<Enchantment>> ORTHOLANCE = List.of(SECOND_WAVE, FLINGING, SEA_SWING, TSUNAMI);
    public static final List<ResourceKey<Enchantment>> MAGIC_CONCH = List.of(CHARTING_CALL, LASTING_MORALE, TAXING_BELLOW);
    public static final List<ResourceKey<Enchantment>> SEA_STAFF = List.of(ENVELOPING_BUBBLE, BOUNCING_BOLT, SEAPAIRING, TRIPLE_SPLASH, SOAK_SEEKING);
    public static final List<ResourceKey<Enchantment>> TOTEM_OF_POSSESSION = List.of(DETONATING_DEATH, RAPID_POSSESSION, SIGHTLESS, ASTRAL_TRANSFERRING);
    public static final List<ResourceKey<Enchantment>> DESOLATE_DAGGER = List.of(IMPENDING_STAB, SATED_BLADE, DOUBLE_STAB);
    public static final List<ResourceKey<Enchantment>> DREADBOW = List.of(PRECISE_VOLLEY, DARK_NOCK, RELENTLESS_DARKNESS, TWILIGHT_PERFECTION, SHADED_RESPITE);
    public static final List<ResourceKey<Enchantment>> SHOT_GUM = List.of(TARGETED_RICOCHET, TRIPLE_SPLIT, BOUNCY_BALL, EXPLOSIVE_FLAVOR);
    public static final List<ResourceKey<Enchantment>> CANDY_CANE_HOOK = List.of(FAR_FLUNG, SHARP_CANE, STRAIGHT_HOOK);
    public static final List<ResourceKey<Enchantment>> SUGAR_STAFF = List.of(SPELL_LASTING, PEPPERMINT_PUNTING, HUMUNGOUS_HEX, MULTIPLE_MINT, SEEKCANDY);

    private static ResourceKey<Enchantment> createKey(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name));
    }
    
    /**
     * Safely get the enchantment level for an item, returning 0 if the enchantment doesn't exist.
     * This avoids crashes when enchantment data files are missing.
     * 
     * @param level The level to get registry access from
     * @param stack The item stack to check
     * @param enchantmentKey The enchantment resource key
     * @return The enchantment level, or 0 if not present or enchantment doesn't exist
     */
    public static int getEnchantmentLevel(net.minecraft.world.level.Level level, net.minecraft.world.item.ItemStack stack, ResourceKey<Enchantment> enchantmentKey) {
        if (level == null || stack == null || stack.isEmpty()) {
            return 0;
        }
        var lookup = level.registryAccess().lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) {
            return 0;
        }
        var holder = lookup.get().get(enchantmentKey);
        if (holder.isEmpty()) {
            return 0;
        }
        return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(holder.get(), stack);
    }
    
    /**
     * Safely get an enchantment holder, returning Optional.empty() if the enchantment doesn't exist.
     * 
     * @param level The level to get registry access from
     * @param enchantmentKey The enchantment resource key
     * @return Optional containing the enchantment holder, or empty if not found
     */
    public static java.util.Optional<net.minecraft.core.Holder<Enchantment>> getEnchantmentHolder(net.minecraft.world.level.Level level, ResourceKey<Enchantment> enchantmentKey) {
        if (level == null) {
            return java.util.Optional.empty();
        }
        var lookup = level.registryAccess().lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) {
            return java.util.Optional.empty();
        }
        var reference = lookup.get().get(enchantmentKey);
        if (reference.isEmpty()) {
            return java.util.Optional.empty();
        }
        // Reference extends Holder, so we can cast it
        return java.util.Optional.of(reference.get());
    }
    
    public static void init() {
        AlexsCaves.LOGGER.info("ACEnchantmentRegistry: Enchantments are now data-driven in 1.21");
    }

    /**
     * Lists one max-level enchanted book per enchantment in {@code category}, the way the 1.20.1 tabs did over an
     * {@code EnchantmentCategory}. The enchantment registry is a datapack registry, so the holders come from the
     * tab's own {@link CreativeModeTab.ItemDisplayParameters} rather than a static lookup; an enchantment whose
     * JSON a datapack removed is simply skipped instead of throwing while the tab builds.
     */
    public static void addAllEnchantsToCreativeTab(CreativeModeTab.ItemDisplayParameters parameters,
                                                   CreativeModeTab.Output output,
                                                   List<ResourceKey<Enchantment>> category) {
        Optional<? extends HolderLookup<Enchantment>> lookup = parameters.holders().lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) {
            return;
        }
        for (ResourceKey<Enchantment> key : category) {
            lookup.get().get(key).ifPresent(holder ->
                    output.accept(EnchantmentHelper.createBook(new EnchantmentInstance(holder, holder.value().getMaxLevel()))));
        }
    }
}
