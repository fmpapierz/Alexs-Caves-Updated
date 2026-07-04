package com.github.alexmodguy.alexscaves.server.potion;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.registries.Registries;

public class ACEffectRegistry {

    public static final RegistrationProvider<MobEffect> DEF_REG = Registration.create(Registries.MOB_EFFECT, AlexsCaves.MODID);
    public static final RegistrationProvider<Potion> POTION_DEF_REG = Registration.create(Registries.POTION, AlexsCaves.MODID);
    public static final Holder<MobEffect> MAGNETIZING = DEF_REG.register("magnetizing", () -> new MagnetizedEffect()).asHolder();
    public static final Holder<MobEffect> STUNNED = DEF_REG.register("stunned", () -> new StunnedEffect()).asHolder();
    public static final Holder<MobEffect> RAGE = DEF_REG.register("rage", () -> new RageEffect()).asHolder();
    public static final Holder<MobEffect> IRRADIATED = DEF_REG.register("irradiated", () -> new IrradiatedEffect()).asHolder();
    public static final Holder<MobEffect> BUBBLED = DEF_REG.register("bubbled", () -> new BubbledEffect()).asHolder();
    public static final Holder<MobEffect> DEEPSIGHT = DEF_REG.register("deepsight", () -> new DeepsightEffect()).asHolder();
    public static final Holder<MobEffect> DARKNESS_INCARNATE = DEF_REG.register("darkness_incarnate", () -> new DarknessIncarnateEffect()).asHolder();
    public static final Holder<MobEffect> SUGAR_RUSH = DEF_REG.register("sugar_rush", () -> new SugarRushEffect()).asHolder();
    public static final RegistryObject<Potion, Potion> MAGNETIZING_POTION = POTION_DEF_REG.register("magnetizing", () -> new Potion("magnetizing", new MobEffectInstance(MAGNETIZING, 3600)));
    public static final RegistryObject<Potion, Potion> LONG_MAGNETIZING_POTION = POTION_DEF_REG.register("long_magnetizing", () -> new Potion("magnetizing", new MobEffectInstance(MAGNETIZING, 9600)));
    public static final RegistryObject<Potion, Potion> DEEPSIGHT_POTION = POTION_DEF_REG.register("deepsight", () -> new Potion("deepsight", new MobEffectInstance(DEEPSIGHT, 3600)));
    public static final RegistryObject<Potion, Potion> LONG_DEEPSIGHT_POTION = POTION_DEF_REG.register("long_deepsight", () -> new Potion("deepsight", new MobEffectInstance(DEEPSIGHT, 9600)));
    public static final RegistryObject<Potion, Potion> GLOWING_POTION = POTION_DEF_REG.register("glowing", () -> new Potion("glowing", new MobEffectInstance(MobEffects.GLOWING, 3600)));
    public static final RegistryObject<Potion, Potion> LONG_GLOWING_POTION = POTION_DEF_REG.register("long_glowing", () -> new Potion("glowing", new MobEffectInstance(MobEffects.GLOWING, 9600)));
    public static final RegistryObject<Potion, Potion> HASTE_POTION = POTION_DEF_REG.register("haste", () -> new Potion("haste", new MobEffectInstance(MobEffects.HASTE, 3600)));
    public static final RegistryObject<Potion, Potion> LONG_HASTE_POTION = POTION_DEF_REG.register("long_haste", () -> new Potion("haste", new MobEffectInstance(MobEffects.HASTE, 9600)));
    public static final RegistryObject<Potion, Potion> STRONG_HASTE_POTION = POTION_DEF_REG.register("strong_haste", () -> new Potion("haste", new MobEffectInstance(MobEffects.HASTE, 1800, 1)));
    public static final RegistryObject<Potion, Potion> STRONG_HUNGER_POTION = POTION_DEF_REG.register("strong_hunger", () -> new Potion("hunger", new MobEffectInstance(MobEffects.HUNGER, 1800, 4)));
    public static final RegistryObject<Potion, Potion> SUGAR_RUSH_POTION = POTION_DEF_REG.register("sugar_rush", () -> new Potion("sugar_rush", new MobEffectInstance(SUGAR_RUSH, 1800)));
    public static final RegistryObject<Potion, Potion> LONG_SUGAR_RUSH_POTION = POTION_DEF_REG.register("long_sugar_rush", () -> new Potion("sugar_rush", new MobEffectInstance(SUGAR_RUSH, 3600)));


    public static void registerBrewingRecipes(net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();
        builder.addMix(Potions.AWKWARD, ACItemRegistry.FERROUSLIME_BALL.get(), MAGNETIZING_POTION.asHolder());
        builder.addMix(MAGNETIZING_POTION.asHolder(), Items.REDSTONE, LONG_MAGNETIZING_POTION.asHolder());
        builder.addMix(Potions.AWKWARD, ACItemRegistry.LANTERNFISH.get(), DEEPSIGHT_POTION.asHolder());
        builder.addMix(DEEPSIGHT_POTION.asHolder(), Items.REDSTONE, LONG_DEEPSIGHT_POTION.asHolder());
        builder.addMix(Potions.AWKWARD, ACItemRegistry.BIOLUMINESSCENCE.get(), GLOWING_POTION.asHolder());
        builder.addMix(GLOWING_POTION.asHolder(), Items.REDSTONE, LONG_GLOWING_POTION.asHolder());
        builder.addMix(Potions.AWKWARD, ACItemRegistry.CORRODENT_TEETH.get(), HASTE_POTION.asHolder());
        builder.addMix(HASTE_POTION.asHolder(), Items.REDSTONE, LONG_HASTE_POTION.asHolder());
        builder.addMix(HASTE_POTION.asHolder(), Items.GLOWSTONE_DUST, STRONG_HASTE_POTION.asHolder());
        builder.addMix(Potions.STRONG_SWIFTNESS, ACItemRegistry.SWEET_TOOTH.get(), SUGAR_RUSH_POTION.asHolder());
        builder.addMix(SUGAR_RUSH_POTION.asHolder(), Items.REDSTONE, LONG_SUGAR_RUSH_POTION.asHolder());
    }

    public static void setup() {
        // Brewing recipes are now registered via RegisterBrewingRecipesEvent
    }

    public static ItemStack createPotion(Holder<Potion> potion) {
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
        return stack;
    }

    public static ItemStack createPotion(RegistryObject<Potion, Potion> potion) {
        return createPotion((Holder<Potion>) potion);
    }

    public static ItemStack createPotion(Potion potion) {
        // For Potion instances, we need to create a direct holder
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Holder.direct(potion)));
        return stack;
    }

    public static ItemStack createSplashPotion(Potion potion) {
        ItemStack stack = new ItemStack(Items.SPLASH_POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Holder.direct(potion)));
        return stack;
    }

    public static ItemStack createLingeringPotion(Potion potion) {
        ItemStack stack = new ItemStack(Items.LINGERING_POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Holder.direct(potion)));
        return stack;
    }

    public static ItemStack createJellybean(Potion potion) {
        ItemStack stack = new ItemStack(ACItemRegistry.JELLY_BEAN.get());
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Holder.direct(potion)));
        return stack;
    }
}
