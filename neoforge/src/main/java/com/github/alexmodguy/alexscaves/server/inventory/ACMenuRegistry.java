package com.github.alexmodguy.alexscaves.server.inventory;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class ACMenuRegistry {

    public static final RegistrationProvider<MenuType<?>> DEF_REG = Registration.create(Registries.MENU, AlexsCaves.MODID);

    public static final RegistryObject<MenuType<?>, MenuType<SpelunkeryTableMenu>> SPELUNKERY_TABLE_MENU = DEF_REG.register("spelunkery_table_menu", () -> new MenuType<SpelunkeryTableMenu>(SpelunkeryTableMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<?>, MenuType<NuclearFurnaceMenu>> NUCLEAR_FURNACE_MENU = DEF_REG.register("nuclear_furnace_menu", () -> new MenuType<NuclearFurnaceMenu>(NuclearFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));

}
