package com.github.alexmodguy.alexscaves.client.model.baked;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

// TODO(26.2-render): The 1.21.1 baked-model API (BakedModelWrapper / getQuads(...) returning
// List<BakedQuad>, BakedQuad.isShade(), per-vertex lightmap packing at index 6) was removed in 26.2.
// Block models are now BlockStateModel + BlockStateModelPart collected via collectParts(...).
// This class previously rewrote each non-shaded quad's lightmap to full brightness (0x00F000F0) to
// make emissive block models glow. That per-quad fullbright rewrite must be reimplemented against the
// new BlockStateModelPart / QuadCollection pipeline. For now this is a transparent delegate so the
// emissive-block-models config path still compiles; the actual fullbright effect is disabled.
public class BakedModelShadeLayerFullbright extends DelegateBlockStateModel {

    public BakedModelShadeLayerFullbright(BlockStateModel originalModel) {
        super(originalModel);
        // TODO(26.2-render): apply fullbright lightmap transform to delegate's parts
    }
}
