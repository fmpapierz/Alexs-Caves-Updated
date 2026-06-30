package com.github.alexmodguy.alexscaves.mixin.client;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import javax.annotation.Nullable;

// 26.2: LevelRenderer was rewritten around a SubmitNodeStorage / LevelRenderState render path. The
// methods this mixin used to target were all REMOVED or moved:
//   - setupRender(Camera, Frustum, boolean, boolean)  -> gone (camera reposition is now
//     repositionCamera(CameraRenderState) + ViewArea#repositionCamera(SectionPos)).
//   - renderSky(Matrix4f, Matrix4f, float, Camera, boolean, Runnable) -> moved to SkyRenderer
//     (LevelRenderer now calls this.skyRenderer.renderEndSky()/renderSkyDisc(...) off a SkyRenderState).
//   - getLightColor(BlockAndTintGetter, BlockState, BlockPos) -> gone (lighting is baked through the
//     LevelRenderState extraction pipeline).
// The PoseStack/VertexBuffer/Tesselator immediate-mode sky drawing this mixin reimplemented no longer
// exists either (skyBuffer/starBuffer/darkBuffer, SUN_LOCATION/MOON_LOCATION removed). All three
// injections are therefore stubbed below and must be reimplemented against the new render path
// (cross-cutting). Original logic is preserved in git history (pre-26.2 LevelRendererMixin).
@Mixin(value = LevelRenderer.class, priority = 800)
public abstract class LevelRendererMixin {

    @Shadow
    @Nullable
    private ViewArea viewArea;

    // TODO(26.2-render): "load far chunks when camera entity != player" fix.
    // Was: @Inject HEAD setupRender(Camera, Frustum, ZZ); on camera section change called
    //   viewArea.repositionCamera(d0, d2). In 26.2 ViewArea#repositionCamera takes a SectionPos and the
    //   camera reposition happens in LevelRenderer#repositionCamera(CameraRenderState). Reimplement by
    //   injecting into the new reposition path (or an extractor) and calling
    //   viewArea.repositionCamera(SectionPos.of(cameraEntityBlockPos)).

    // TODO(26.2-render): cave-biome sky override (ClientProxy.acSkyOverrideAmount / processSkyColor /
    //   primordial-boss sky). Was a full override of renderSky(...). Sky is now drawn by SkyRenderer from
    //   a SkyRenderState; the override must be reimplemented by populating that render state
    //   (LevelRenderState skyColor / SkyRenderState) rather than via this mixin.

    // TODO(26.2-render): EnergizedGalenaBlock emissive light. Was @Inject HEAD getLightColor(
    //   BlockAndTintGetter, BlockState, BlockPos) returning packed sky<<20 | block<<4 with block light
    //   forced to (lightEmission - 1). LevelRenderer#getLightColor no longer exists in 26.2; reimplement
    //   through the new lighting/extraction pipeline.
}
