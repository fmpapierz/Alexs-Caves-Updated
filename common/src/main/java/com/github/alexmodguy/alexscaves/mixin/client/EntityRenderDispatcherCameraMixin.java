package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSourceEntity;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Two hooks on the entity submit pass, both serving AC's nested entity rendering (riders on a mount, mobs
 * held in a jaw or hand, the entity inside the Notor's hologram).
 *
 * <p>The first captures the {@link CameraRenderState}: {@code EntityRenderDispatcher#submit} needs one, and
 * vanilla passes it only as far as {@code EntityRenderer#submit} — a {@code RenderLayer} never receives it.</p>
 *
 * <p>The second skips the level pass's own draw of an entity AC has already drawn nested, which is what the
 * 1.21.1 {@code RenderLivingEvent.Pre} handler did. The block is consumed as it is read, so it self-clears
 * the moment the entity stops being carried.</p>
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherCameraMixin {

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private <S extends EntityRenderState> void ac_captureCameraAndSkipNested(S renderState, CameraRenderState camera, double x, double y, double z,
                                                                            PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                                                            CallbackInfo ci) {
        ACNestedEntityRenderer.setCurrentCamera(camera);
        Entity source = renderState instanceof ACRenderStateSourceEntity src ? src.ac_getSourceEntityRaw() : null;
        if (source != null && ACNestedEntityRenderer.consumeBlockedRender(source) && !AlexsCaves.PROXY.isFirstPersonPlayer(source)) {
            ci.cancel();
        }
    }
}
