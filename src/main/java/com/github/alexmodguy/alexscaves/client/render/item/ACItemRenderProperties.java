package com.github.alexmodguy.alexscaves.client.render.item;

import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class ACItemRenderProperties implements IClientItemExtensions {

    // TODO(26.2-render): BlockEntityWithoutLevelRenderer (ISTER) and IClientItemExtensions#getCustomRenderer were
    // removed in 26.2. Custom in-hand/GUI item rendering now goes through the SpecialModelRenderer pipeline
    // (net.minecraft.client.renderer.special.SpecialModelRenderer / NoDataSpecialModelRenderer, registered via
    // SpecialModelRenderers + item model JSON "model":"minecraft:special"). The previous implementation returned a new
    // ACItemstackRenderer() from getCustomRenderer(); that logic must be re-expressed as one or more SpecialModelRenderer
    // implementations. See ACItemstackRenderer for the preserved per-item model/texture render logic.
}
