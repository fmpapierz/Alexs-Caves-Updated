package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACWorldRenderHandler;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The first-person raygun beams, which have no entity of their own to hang off: in first person the camera
 * entity's model is not drawn, so {@code LivingEntityRendererSubmitMixin} never runs for it.
 *
 * <p>{@code submitFeatures} is the level pass's one collection point — it is where vanilla submits entities,
 * block entities and particles — and its pose stack starts at identity, i.e. the camera's position in world
 * axes. That is exactly the frame the 1.21.1 {@code RenderLevelStageEvent} handler drew these in, and the
 * only thing that moved is that the submit is now collected here and drawn later by the frame graph, so the
 * render types decide the pass rather than the stage the call was made from.</p>
 */
@Mixin(LevelRenderer.class)
public class LevelRendererFirstPersonRaysMixin {

    @Inject(method = "submitFeatures", at = @At("TAIL"), require = 1)
    private void ac_submitFirstPersonRays(LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector,
                                          boolean renderOutline, CallbackInfo ci) {
        ACWorldRenderHandler.submitFirstPersonRaygunRays(levelRenderState.cameraRenderState.pos,
                submitNodeCollector, ACEntityRenderHelper.partialTick());
    }
}
