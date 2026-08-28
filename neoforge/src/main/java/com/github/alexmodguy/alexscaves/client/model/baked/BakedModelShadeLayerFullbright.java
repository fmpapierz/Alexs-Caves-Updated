package com.github.alexmodguy.alexscaves.client.model.baked;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes the unshaded faces of an emissive AC block model render at full brightness — uranium ore, abyssmarine
 * bricks, the ambersol, and the rest of the shared {@code ACFullbrightBlockModels} list. Wrapped around the
 * baked model in {@code ModelEvent.ModifyBakingResult}, gated on the {@code emissive_block_models} config.
 * The which-states matching and the per-quad decision are the shared {@code ACFullbrightBlockModels} (Fabric
 * wraps with its own {@code FabricFullbrightBlockModel} over the same helper); this class is NeoForge's
 * wrapper: it rebuilds quads in NeoForge's patched record shape, and NeoForge adds a level-aware
 * {@code collectParts} overload that also has to be intercepted, which {@link DelegateBlockStateModel} makes
 * convenient.
 *
 * <p>Quads are transformed once per distinct delegate part rather than per call: {@code collectParts} runs
 * on the chunk meshing workers for every block, and the parts a model hands back are long-lived bakery
 * objects. Both the part cache and the per-part quad lists are therefore built eagerly and shared.
 */
public class BakedModelShadeLayerFullbright extends DelegateBlockStateModel {

    /** Meshing is multi-threaded, and the same delegate part comes back for every block of the state. */
    private final Map<BlockStateModelPart, BlockStateModelPart> wrappedParts = new ConcurrentHashMap<>();

    public BakedModelShadeLayerFullbright(BlockStateModel originalModel) {
        super(originalModel);
    }

    @Override
    @Deprecated
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        int from = parts.size();
        super.collectParts(random, parts);
        this.brightenCollected(parts, from);
    }

    // NeoForge's level-aware overload. It does not route through the deprecated one (DelegateBlockStateModel
    // forwards each to the matching method on the delegate), so both have to wrap.
    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        int from = parts.size();
        super.collectParts(level, pos, state, random, parts);
        this.brightenCollected(parts, from);
    }

    /** Replaces in place only what this call appended — the list is the caller's and may already hold parts. */
    private void brightenCollected(List<BlockStateModelPart> parts, int from) {
        for (int i = from; i < parts.size(); i++) {
            parts.set(i, this.wrappedParts.computeIfAbsent(parts.get(i), FullbrightPart::new));
        }
    }

    /** A model part whose unshaded quads have been re-emitted with full light emission. */
    private static final class FullbrightPart implements BlockStateModelPart {

        private final BlockStateModelPart delegate;
        private final Map<Direction, List<BakedQuad>> culledQuads = new EnumMap<>(Direction.class);
        private final List<BakedQuad> unculledQuads;

        private FullbrightPart(BlockStateModelPart delegate) {
            this.delegate = delegate;
            for (Direction direction : Direction.values()) {
                this.culledQuads.put(direction, brighten(delegate.getQuads(direction)));
            }
            this.unculledQuads = brighten(delegate.getQuads(null));
        }

        private static List<BakedQuad> brighten(List<BakedQuad> quads) {
            if (quads.isEmpty()) {
                return List.of();
            }
            List<BakedQuad> out = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) {
                out.add(ACFullbrightBlockModels.needsFullbright(quad) ? withFullbrightEmission(quad) : quad);
            }
            return List.copyOf(out);
        }

        /** NeoForge's record shape: its patches add ambient occlusion to MaterialInfo and normals/colors to BakedQuad. */
        private static BakedQuad withFullbrightEmission(BakedQuad quad) {
            BakedQuad.MaterialInfo info = quad.materialInfo();
            BakedQuad.MaterialInfo bright = new BakedQuad.MaterialInfo(info.sprite(), info.layer(),
                    info.itemRenderType(), info.tintIndex(), info.shade(), ACFullbrightBlockModels.FULLBRIGHT_EMISSION,
                    info.ambientOcclusion());
            return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                    quad.direction(), bright, quad.bakedNormals(), quad.bakedColors());
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction == null ? this.unculledQuads : this.culledQuads.get(direction);
        }

        @Override
        @Deprecated
        public boolean useAmbientOcclusion() {
            return this.delegate.useAmbientOcclusion();
        }

        @Override
        public TriState ambientOcclusion() {
            return this.delegate.ambientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return this.delegate.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return this.delegate.materialFlags();
        }
    }
}
