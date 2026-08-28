package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.event.ACWorldRenderHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AC's own draws that hang off a living entity: the third-person raygun beams and the Darkness Incarnate
 * shadow trail. This is the exact point NeoForge fires {@code RenderLivingEvent.Post} from — the tail of
 * {@code submit}, after the renderer has popped its own transform — so the pose stack sits at the entity's
 * interpolated position, which is the frame both draws are expressed in.
 *
 * <p>An entity AC has already drawn nested (a rider, a mob in a jaw) never reaches here twice:
 * {@code EntityRenderDispatcherCameraMixin} cancels the level pass's own dispatch for it, so only the nested
 * submit runs and the trail follows the entity where AC actually drew it.</p>
 */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererSubmitMixin {

    @Inject(method = "submit", at = @At("TAIL"), require = 1)
    private void ac_postSubmitLiving(LivingEntityRenderState state, PoseStack poseStack,
                                     SubmitNodeCollector submitNodeCollector, CameraRenderState camera,
                                     CallbackInfo ci) {
        ACWorldRenderHandler.postRenderLiving(state, poseStack, submitNodeCollector);
    }
}
