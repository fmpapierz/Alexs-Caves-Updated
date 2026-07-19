package com.github.alexmodguy.alexscaves.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.MapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TODO(26.2-render): In 26.2 MapRenderer.MapInstance was removed; map drawing moved to
// MapRenderer#render(MapRenderState, PoseStack, SubmitNodeCollector, boolean, int) and the old
// MultiBufferSource path is now a SubmitNodeCollector. We capture the PoseStack/light here so the
// ClientEvents map overlay still has a transform to work from, but the buffer is now an opaque
// SubmitNodeCollector (stored as Object) and the actual map quad emission needs reworking.
@Mixin(MapRenderer.class)
public class MapRendererMapInstanceMixin {

    @Inject(
            method = {"Lnet/minecraft/client/renderer/MapRenderer;render(Lnet/minecraft/client/renderer/state/MapRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ZI)V"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    private void ac_render(MapRenderState mapRenderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, boolean inFrame, int packedLighting, CallbackInfo ci) {
        // TODO(26.2-render): the underground-cabin map-icon overlay is disabled until the SubmitNodeCollector map
        // pipeline is reimplemented (see ClientProxy#renderVanillaMapDecoration). Previously captured the PoseStack /
        // buffer / packed light for the overlay draw; no-op for now on both loaders.
    }
}
