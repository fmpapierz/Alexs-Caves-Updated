package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.item.BiomeTreatItem;
import com.github.alexmodguy.alexscaves.server.item.CaveInfoItem;
import com.github.alexmodguy.alexscaves.server.item.GazingPearlItem;
import com.github.alexmodguy.alexscaves.server.item.JellyBeanItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * AC's four dynamic item tints, as 26.2 {@link ItemTintSource}s.
 *
 * <p>1.21.1 registered these as {@code ItemColor} lambdas on a NeoForge event, keyed by item, and the model's
 * {@code tintindex} picked which one ran. 26.2 inverted that: a tint source is a data type with a MapCodec,
 * registered by {@link Identifier}, and it only ever runs if the item's model JSON opts in with a matching
 * {@code tints} entry. So each of these needs BOTH halves -- the class here and the array position in
 * {@code assets/alexscaves/items/<item>.json}, whose index is the model layer it tints.</p>
 *
 * <p>Everything is in {@code :common} deliberately: the sources are pure data plus a call into the item classes,
 * so both loaders register the same four codecs under the same four ids and a world saved on one reads on the
 * other. Only the registration call differs -- NeoForge has {@code RegisterColorHandlersEvent.ItemTintSources},
 * Fabric needs the access-widened {@code ItemTintSources.ID_MAPPER}.</p>
 *
 * <p>Implementing a vanilla INTERFACE from {@code :common} is normally forbidden here, because Fabric's API adds
 * methods to some of them and the result compiles on NeoForge and fails on Fabric. Checked before writing this:
 * no fabric-api module for 26.2 mentions {@code ItemTintSource} at all, and it declares only
 * {@code calculate} and {@code type}.</p>
 *
 * <p><b>Every value is forced opaque.</b> 26.2 multiplies a tint into the quad colour with {@code ARGB.multiply},
 * which multiplies the alpha channel too, so a bare RGB tint (alpha 0) makes the layer vanish rather than
 * colouring it. That is the same trap the siren light's lens hit. The 1.21.1 registrations did this by hand with
 * {@code | 0xFF000000} on two of the four; doing it here for all four is uniform and cannot be forgotten.</p>
 */
public final class ACItemTintSources {

    /** The cave tablet's and cave codex's biome colour. Model layer 1 for both -- the text and the corners. */
    public static final Identifier CAVE_INFO_BIOME = id("cave_info_biome");
    /** The gazing pearl's reputation shimmer. Model layer 0. */
    public static final Identifier GAZING_PEARL = id("gazing_pearl");
    /** The jelly bean's potion/rainbow colour. Model layer 0. */
    public static final Identifier JELLY_BEAN = id("jelly_bean");
    /** The biome treat's biome colour. Model layer 1. */
    public static final Identifier BIOME_TREAT = id("biome_treat");

    private ACItemTintSources() {
    }

    /**
     * Hands each id and codec to the loader's registration sink: {@code event::register} on NeoForge,
     * {@code ItemTintSources.ID_MAPPER::put} on Fabric. Must run before item models are parsed -- an unknown
     * tint type is a model parse error, not a fallback.
     */
    public static void register(BiConsumer<Identifier, MapCodec<? extends ItemTintSource>> out) {
        out.accept(CAVE_INFO_BIOME, CaveInfoBiome.MAP_CODEC);
        out.accept(GAZING_PEARL, GazingPearl.MAP_CODEC);
        out.accept(JELLY_BEAN, JellyBean.MAP_CODEC);
        out.accept(BIOME_TREAT, BiomeTreat.MAP_CODEC);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AlexsCaves.MODID, path);
    }

    /**
     * {@code CaveInfoItem.getBiomeColorOf(level, stack, false)}, which is the 1.21.1 lambda for CAVE_TABLET and
     * CAVE_CODEX both. {@code darken} stays false: it is the conversion crucible's variant, not the item's.
     *
     * <p>The level is nullable here and the 1.21.1 lambda read {@code Minecraft.getInstance().level}, which is
     * equally null outside a world, so the behaviour off the title screen is unchanged. {@code getBiomeColor}
     * already guards for it.</p>
     */
    public record CaveInfoBiome() implements ItemTintSource {
        public static final MapCodec<CaveInfoBiome> MAP_CODEC = MapCodec.unit(new CaveInfoBiome());

        @Override
        public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return ARGB.opaque(CaveInfoItem.getBiomeColorOf(level, itemStack, false));
        }

        @Override
        public MapCodec<CaveInfoBiome> type() {
            return MAP_CODEC;
        }
    }

    /** {@code GazingPearlItem.getPearlColor(stack)} -- animates off wall-clock time, so it shimmers per frame. */
    public record GazingPearl() implements ItemTintSource {
        public static final MapCodec<GazingPearl> MAP_CODEC = MapCodec.unit(new GazingPearl());

        @Override
        public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return ARGB.opaque(GazingPearlItem.getPearlColor(itemStack));
        }

        @Override
        public MapCodec<GazingPearl> type() {
            return MAP_CODEC;
        }
    }

    /**
     * {@code JellyBeanItem.getBeanColor(stack)} -- the potion colour, or a wall-clock rainbow for a rainbow bean.
     * The same function the eat particle calls, so the bean and its crumbs agree.
     */
    public record JellyBean() implements ItemTintSource {
        public static final MapCodec<JellyBean> MAP_CODEC = MapCodec.unit(new JellyBean());

        @Override
        public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return ARGB.opaque(JellyBeanItem.getBeanColor(itemStack));
        }

        @Override
        public MapCodec<JellyBean> type() {
            return MAP_CODEC;
        }
    }

    /** {@code BiomeTreatItem.getBiomeTreatColorOf(level, stack)} -- rainbow until a biome has been recorded. */
    public record BiomeTreat() implements ItemTintSource {
        public static final MapCodec<BiomeTreat> MAP_CODEC = MapCodec.unit(new BiomeTreat());

        @Override
        public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return ARGB.opaque(BiomeTreatItem.getBiomeTreatColorOf(level, itemStack));
        }

        @Override
        public MapCodec<BiomeTreat> type() {
            return MAP_CODEC;
        }
    }
}
