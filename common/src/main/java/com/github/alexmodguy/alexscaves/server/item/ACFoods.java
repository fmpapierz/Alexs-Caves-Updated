package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public class ACFoods {
    public static final FoodProperties TRILOCARIS_TAIL = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.3F).build();
    public static final FoodProperties TRILOCARIS_TAIL_COOKED = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.5F).build();
    public static final FoodProperties PINE_NUTS = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.175F).build();
    public static final FoodProperties DINOSAUR_NUGGETS = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.3F).build();
    public static final FoodProperties SERENE_SALAD = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.35F).build();
    public static final FoodProperties SEETHING_STEW = (new FoodProperties.Builder()).nutrition(6).saturationModifier(0.6F).build();
    public static final Consumable SEETHING_STEW_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(ACEffectRegistry.RAGE, 2200), 1.0F)).build();
    public static final FoodProperties PRIMORDIAL_SOUP = (new FoodProperties.Builder()).nutrition(6).saturationModifier(0.6F).build();
    public static final Consumable PRIMORDIAL_SOUP_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HASTE, 800), 1.0F)).build();
    public static final FoodProperties RADGILL = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.2F).build();
    public static final Consumable RADGILL_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(ACEffectRegistry.IRRADIATED, 2000), 1.0F)).build();
    public static final FoodProperties RADGILL_COOKED = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.3F).build();
    public static final Consumable RADGILL_COOKED_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(ACEffectRegistry.IRRADIATED, 1000), 0.1F)).build();
    public static final FoodProperties SPELUNKIE = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final FoodProperties SLAM = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.5F).build();
    public static final Consumable SLAM_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.STRENGTH, 400), 1.0F)).build();
    public static final FoodProperties SOYLENT_GREEN = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.35F).alwaysEdible().build();
    public static final FoodProperties LANTERNFISH = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.175F).build();
    public static final FoodProperties LANTERNFISH_COOKED = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.3F).build();
    public static final FoodProperties TRIPODFISH = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.2F).build();
    public static final FoodProperties TRIPODFISH_COOKED = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.34F).build();
    public static final FoodProperties SEA_PIG = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.2F).build();
    public static final Consumable SEA_PIG_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 1200), 0.7F)).build();
    public static final FoodProperties MUSSEL_COOKED = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.3F).build();
    public static final FoodProperties DEEP_SEA_SUSHI_ROLL = (new FoodProperties.Builder()).nutrition(7).saturationModifier(0.4F).build();
    public static final FoodProperties STINKY_FISH = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable STINKY_FISH_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(ACEffectRegistry.STUNNED, 100), 1.0F)).build();
    public static final FoodProperties VESPER_WING = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.2F).build();
    public static final Consumable VESPER_WING_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 1200), 1.0F)).build();
    public static final FoodProperties VESPER_SOUP = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.3F).alwaysEdible().build();
    public static final Consumable VESPER_SOUP_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400), 1.0F)).build();
    public static final FoodProperties DARKENED_APPLE = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.35F).alwaysEdible().build();

    public static final FoodProperties BLOCK_OF_CHOCOLATE = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable BLOCK_OF_CHOCOLATE_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties BLOCK_OF_FROSTING = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable BLOCK_OF_FROSTING_CONSUMABLE = sugarRush(0.02F);
    public static final FoodProperties SWEET_PUFF = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable SWEET_PUFF_CONSUMABLE = sugarRush(0.02F);
    public static final FoodProperties CAKE_LAYER = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable CAKE_LAYER_CONSUMABLE = sugarRush(0.02F);
    public static final FoodProperties COOKIE = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable COOKIE_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties COOKIE_HALF = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.05F).build();
    public static final Consumable COOKIE_HALF_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties DOUGH = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable DOUGH_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties LICOROOT = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.1F).build();
    public static final Consumable LICOROOT_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NAUSEA, 200), 0.1F)).build();
    public static final FoodProperties LICOROOT_VINE = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable LICOROOT_VINE_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NAUSEA, 200), 0.1F)).build();
    public static final FoodProperties SMALL_PEPPERMINT = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.15F).build();
    public static final Consumable SMALL_PEPPERMINT_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties LARGE_PEPPERMINT = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.15F).build();
    public static final Consumable LARGE_PEPPERMINT_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties VANILLA_ICE_CREAM = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.2F).build();
    public static final Consumable VANILLA_ICE_CREAM_CONSUMABLE = sugarRush(0.03F);
    public static final FoodProperties CHOCOLATE_ICE_CREAM = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.2F).build();
    public static final Consumable CHOCOLATE_ICE_CREAM_CONSUMABLE = sugarRush(0.03F);
    public static final FoodProperties SWEETBERRY_ICE_CREAM = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.2F).build();
    public static final Consumable SWEETBERRY_ICE_CREAM_CONSUMABLE = sugarRush(0.03F);
    public static final FoodProperties SUNDAE = (new FoodProperties.Builder()).nutrition(12).saturationModifier(0.35F).build();
    public static final Consumable SUNDAE_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 400), 0.2F)).build();
    public static final FoodProperties SPRINKLES = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable SPRINKLES_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties GIANT_SWEETBERRY = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.2F).build();
    public static final FoodProperties CANDY_CANE = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable CANDY_CANE_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties CANDY_CANE_POLE = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable CANDY_CANE_POLE_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties LOLLIPOP_BUNCH = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable LOLLIPOP_BUNCH_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties FROSTMINT = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.1F).build();
    public static final Consumable FROSTMINT_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties SUGAR_GLASS = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable SUGAR_GLASS_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties SUNDROP = (new FoodProperties.Builder()).nutrition(5).saturationModifier(0.2F).build();
    public static final Consumable SUNDROP_CONSUMABLE = sugarRush(0.05F);
    public static final FoodProperties GUMMY_RING = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.15F).build();
    public static final Consumable GUMMY_RING_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties ROCK_CANDY = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable ROCK_CANDY_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties JELLY_BEAN = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.05F).build();
    // Jelly beans and biome treats spawn their OWN coloured JELLY_BEAN_EAT crumbs from onUseTick, so vanilla's
    // uncoloured ones have to be OFF or you get both -- which is exactly the "half the crumbs are white" report.
    // In 1.21.1 that came free: both items used UseAnim.DRINK and LivingEntity only spawned item particles for
    // EAT. In 26.2 the switch moved onto the consumable component's hasConsumeParticles, which defaultDrink()
    // clears -- and note that overriding Item#getUseAnimation does NOT do it (BiomeTreatItem still overrides it
    // to DRINK and still emitted white crumbs; that override only changes the held pose). sound(GENERIC_EAT)
    // restores the getDrinkingSound override both classes had in 1.21.1, and consumeSeconds 0.8F matches the 16
    // ticks getUseDuration returns, so the eat sound keeps its cadence.
    public static final Consumable JELLY_BEAN_CONSUMABLE = Consumables.defaultDrink().consumeSeconds(0.8F).sound(SoundEvents.GENERIC_EAT).build();
    public static final FoodProperties GINGERBREAD = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.1F).build();
    public static final Consumable GINGERBREAD_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties GINGERBREAD_HALF = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable GINGERBREAD_HALF_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties GINGERBREAD_CRUMBS = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable GINGERBREAD_CRUMBS_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties PURPLE_SODA_BOTTLE = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final Consumable PURPLE_SODA_BOTTLE_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties SWEETISH_FISH = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.2F).build();
    public static final Consumable SWEETISH_FISH_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties GELATIN = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.25F).build();
    public static final Consumable GELATIN_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties HOT_CHOCOLATE_BOTTLE = (new FoodProperties.Builder()).nutrition(4).saturationModifier(0.25F).build();
    public static final Consumable HOT_CHOCOLATE_BOTTLE_CONSUMABLE = sugarRush(0.02F);
    public static final FoodProperties PEPPERMINT_POWDER = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();
    public static final Consumable PEPPERMINT_POWDER_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties CARAMEL = (new FoodProperties.Builder()).nutrition(2).saturationModifier(0.3F).build();
    public static final Consumable CARAMEL_CONSUMABLE = sugarRush(0.04F);
    public static final FoodProperties CARAMEL_APPLE = (new FoodProperties.Builder()).nutrition(6).saturationModifier(0.2F).build();
    public static final Consumable CARAMEL_APPLE_CONSUMABLE = sugarRush(0.02F);
    public static final FoodProperties GUMBALL_PILE = (new FoodProperties.Builder()).nutrition(3).saturationModifier(0.2F).build();
    public static final Consumable GUMBALL_PILE_CONSUMABLE = sugarRush(0.01F);
    public static final FoodProperties ALEX_MEAL = (new FoodProperties.Builder()).nutrition(40).saturationModifier(5.0F).build();
    public static final Consumable ALEX_MEAL_CONSUMABLE = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NAUSEA, 200), 1.0F)).onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 48000), 1.0F)).build();
    public static final FoodProperties BIOME_TREAT = (new FoodProperties.Builder()).nutrition(20).saturationModifier(0.1F).build();
    /** See {@link #JELLY_BEAN_CONSUMABLE} — the biome treat emits the same coloured crumb and needs the same gate. */
    public static final Consumable BIOME_TREAT_CONSUMABLE = Consumables.defaultDrink().sound(SoundEvents.GENERIC_EAT).build();
    public static final FoodProperties BIOME_TREAT_DONE = (new FoodProperties.Builder()).nutrition(1).saturationModifier(0.1F).build();

    private static Consumable sugarRush(float probability) {
        return Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), probability)).build();
    }

}
