package com.github.alexmodguy.alexscaves.client.model.baked;

import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The loader-agnostic half of AC's emissive ("fullbright") block models: which block states qualify, and which
 * quads need re-emitting. Each loader wraps the baked model with its own class — NeoForge's
 * {@code BakedModelShadeLayerFullbright} (from {@code ModelEvent.ModifyBakingResult}) and Fabric's
 * {@code FabricFullbrightBlockModel} (from model-loading-api's {@code AfterBakeBlock}) — both gated on the
 * {@code emissive_block_models} config. The record REBUILD stays per loader: NeoForge patches extra components
 * into {@link BakedQuad}/{@code MaterialInfo} (baked normals/colors, ambient occlusion), so the two loaders
 * construct different record shapes from the same decision made here.
 *
 * <p>26.2 background: there is no {@code BakedModel#getQuads} any more, models emit
 * {@code BlockStateModelPart}s, and a {@link BakedQuad} is an immutable record. The 1.21.1 trick — rewriting
 * each non-shaded quad's per-vertex lightmap to {@code 0x00F000F0} — has a direct successor:
 * {@link BakedQuad.MaterialInfo#lightEmission()} is a 0..15 per-quad emission that
 * {@code VertexConsumer#putBlockBakedQuad} folds into the vertex light through
 * {@code LightCoordsUtil.lightCoordsWithEmission}, and emission 15 packs to exactly {@code 0x00F000F0}.
 * So the port rebuilds each unshaded quad with {@code lightEmission = 15} instead of touching vertices.
 */
public final class ACFullbrightBlockModels {

    /** Block light and sky light 15, i.e. the packed {@code 0x00F000F0} the 1.21.1 version wrote by hand. */
    public static final int FULLBRIGHT_EMISSION = 15;

    /**
     * The models whose unshaded faces render at full brightness. Kept verbatim from the 1.21.1 list, which was
     * matched with {@code ModelResourceLocation#toString().startsWith(...)} — hence the trailing {@code '#'} on
     * the whole-block entries and the bare-prefix {@code alexscaves:abyssmarine_}.
     */
    private static final List<String> FULLBRIGHTS = List.of(
            "alexscaves:ambersol#", "alexscaves:radrock_uranium_ore#", "alexscaves:acidic_radrock#",
            "alexscaves:uranium_rod#axis=x", "alexscaves:uranium_rod#axis=y", "alexscaves:uranium_rod#axis=z",
            "alexscaves:block_of_uranium#", "alexscaves:abyssal_altar#active=true", "alexscaves:abyssmarine_",
            "alexscaves:peering_coprolith#", "alexscaves:forsaken_idol#", "alexscaves:magnetic_light#",
            "alexscaves:tremorzilla_egg#");

    private ACFullbrightBlockModels() {
    }

    public static boolean isFullbright(BlockState state) {
        String key = fullbrightKey(state);
        for (String prefix : FULLBRIGHTS) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Rebuilds the string a 1.21.1 {@code ModelResourceLocation} printed for a block state variant,
     * {@code "namespace:path#prop=value,prop=value"}. {@code BlockState#getValues()} walks the state
     * definition's property keys, which come from an {@code ImmutableSortedMap} keyed by property name, so the
     * property order is the same one the old variant string had — which is what lets an entry like
     * {@code alexscaves:abyssal_altar#active=true} still match a state that has further properties after it.
     */
    private static String fullbrightKey(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock())
                + "#"
                + state.getValues().map(Object::toString).collect(Collectors.joining(","));
    }

    /**
     * Whether the quad is one the loaders' wrappers must rebuild with {@link #FULLBRIGHT_EMISSION}: an unshaded
     * quad not already at full emission. The shade test is the same one 1.21.1's {@code BakedQuad#isShade()}
     * made — a shaded face is a normal lit face, an unshaded one is the emissive layer the model author flagged.
     */
    public static boolean needsFullbright(BakedQuad quad) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        return !info.shade() && info.lightEmission() < FULLBRIGHT_EMISSION;
    }
}
