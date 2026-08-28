package com.github.alexmodguy.alexscaves.fabric.client;

import com.github.alexmodguy.alexscaves.client.model.baked.ACFullbrightBlockModels;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fabric's wrapper for AC's emissive block models: delegates the vanilla {@link BlockStateModel} surface and
 * re-emits each collected part's unshaded quads at full brightness through the shared
 * {@link ACFullbrightBlockModels}. NeoForge's counterpart is {@code BakedModelShadeLayerFullbright}, which
 * additionally has to intercept NeoForge's level-aware {@code collectParts} overload — vanilla (and therefore
 * Fabric) only has the random-source one.
 *
 * <p>Quads are transformed once per distinct delegate part rather than per call: {@code collectParts} runs on
 * the chunk meshing workers for every block, and the parts a model hands back are long-lived bakery objects.
 * Both the part cache and the per-part quad lists are therefore built eagerly and shared.
 */
public class FabricFullbrightBlockModel implements BlockStateModel {

    private final BlockStateModel delegate;

    /** Meshing is multi-threaded, and the same delegate part comes back for every block of the state. */
    private final Map<BlockStateModelPart, BlockStateModelPart> wrappedParts = new ConcurrentHashMap<>();

    public FabricFullbrightBlockModel(BlockStateModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        int from = parts.size();
        this.delegate.collectParts(random, parts);
        // Replaces in place only what this call appended — the list is the caller's and may already hold parts.
        for (int i = from; i < parts.size(); i++) {
            parts.set(i, this.wrappedParts.computeIfAbsent(parts.get(i), FullbrightPart::new));
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.delegate.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return this.delegate.materialFlags();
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

        /** Vanilla's record shape (NeoForge patches extra components in; Fabric compiles against vanilla). */
        private static BakedQuad withFullbrightEmission(BakedQuad quad) {
            BakedQuad.MaterialInfo info = quad.materialInfo();
            BakedQuad.MaterialInfo bright = new BakedQuad.MaterialInfo(info.sprite(), info.layer(),
                    info.itemRenderType(), info.tintIndex(), info.shade(), ACFullbrightBlockModels.FULLBRIGHT_EMISSION);
            return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                    quad.direction(), bright);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction == null ? this.unculledQuads : this.culledQuads.get(direction);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return this.delegate.useAmbientOcclusion();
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
