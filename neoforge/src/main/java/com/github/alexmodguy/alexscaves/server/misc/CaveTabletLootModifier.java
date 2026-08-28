package com.github.alexmodguy.alexscaves.server.misc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.util.function.Predicate;

public class CaveTabletLootModifier implements IGlobalLootModifier {

    private static final MapCodec<ResourceKey<Biome>> ENTRY_CODEC = ResourceKey.codec(Registries.BIOME).fieldOf("biome");

    public static final MapCodec<CaveTabletLootModifier> CODEC =
            RecordCodecBuilder.mapCodec(inst ->
                    inst.group(
                                    ENTRY_CODEC.forGetter((configuration) -> configuration.biome),
                                    Codec.BOOL.fieldOf("replace").forGetter((configuration) -> configuration.replace),
                                    LOOT_CONDITIONS_CODEC.fieldOf("conditions").forGetter(lm -> lm.conditions)
                            )
                            .apply(inst, CaveTabletLootModifier::new));

    private final ResourceKey<Biome> biome;
    private final boolean replace;

    private final LootItemCondition[] conditions;

    private final Predicate<LootContext> orConditions;

    protected CaveTabletLootModifier(ResourceKey<Biome> biome, boolean replace, LootItemCondition[] conditionsIn) {
        this.biome = biome;
        this.replace = replace;
        this.conditions = conditionsIn;
        this.orConditions = (context) -> {
            for (LootItemCondition condition : conditionsIn) {
                if (condition.test(context)) return true;
            }
            return false;
        };
    }

    @NotNull
    @Override
    public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        return this.orConditions.test(context) ? this.doApply(generatedLoot, context) : generatedLoot;
    }

    @Nonnull
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        // Chance roll, tablet creation and the replace semantics live in the shared ACLootInjection
        // (Fabric reaches the same code through LootTableEvents.MODIFY_DROPS).
        ACLootInjection.appendCaveTablet(biome, replace, generatedLoot, context);
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    public int priority() {
        return IGlobalLootModifier.DEFAULT_PRIORITY;
    }
}
