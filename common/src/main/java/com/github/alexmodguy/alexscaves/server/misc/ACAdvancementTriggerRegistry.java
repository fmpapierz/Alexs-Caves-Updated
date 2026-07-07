package com.github.alexmodguy.alexscaves.server.misc;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.core.registries.Registries;

public class ACAdvancementTriggerRegistry {

    public static final RegistrationProvider<CriterionTrigger<?>> DEF_REG = Registration.create(Registries.TRIGGER_TYPE, AlexsCaves.MODID);

    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> KILL_MOB_WITH_GALENA_GAUNTLET = DEF_REG.register("kill_mob_with_galena_gauntlet", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> FINISHED_QUARRY = DEF_REG.register("finished_quarry", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> DINOSAURS_MINECART = DEF_REG.register("dinosaurs_minecart", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> CAVE_PAINTING = DEF_REG.register("cave_painting", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> MYSTERY_CAVE_PAINTING = DEF_REG.register("mystery_cave_painting", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> SUMMON_LUXTRUCTOSAURUS = DEF_REG.register("summon_luxtructosaurus", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> ATLATITAN_STOMP = DEF_REG.register("atlatitan_stomp", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> ENTER_ACID_WITH_ARMOR = DEF_REG.register("enter_acid_with_armor", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> ACID_CREATE_RUST = DEF_REG.register("acid_create_rust", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> REMOTE_DETONATION = DEF_REG.register("remote_detonation", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> STOP_NUCLEAR_FURNACE_MELTDOWN = DEF_REG.register("stop_nuclear_furnace_meltdown", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> HATCH_TREMORZILLA_EGG = DEF_REG.register("hatch_tremorzilla_egg", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> TREMORZILLA_KILL_BEAM = DEF_REG.register("tremorzilla_kill_beam", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> STALKED_BY_DEEP_ONE = DEF_REG.register("stalked_by_deep_one", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> DEEP_ONE_TRADE = DEF_REG.register("deep_one_trade", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> DEEP_ONE_NEUTRAL = DEF_REG.register("deep_one_neutral", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> DEEP_ONE_HELPFUL = DEF_REG.register("deep_one_helpful", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> UNDERZEALOT_SACRIFICE = DEF_REG.register("underzealot_sacrifice", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> BEHOLDER_FAR_AWAY = DEF_REG.register("beholder_far_away", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> EAT_DARKENED_APPLE = DEF_REG.register("eat_darkened_apple", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> FROSTMINT_EXPLOSION = DEF_REG.register("frostmint_explosion", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> CONVERT_BIOME = DEF_REG.register("convert_biome", ACAdvancementTrigger::new);
    public static final RegistryObject<CriterionTrigger<?>, ACAdvancementTrigger> CONVERT_NETHER_BIOME = DEF_REG.register("convert_nether_biome", ACAdvancementTrigger::new);
}
