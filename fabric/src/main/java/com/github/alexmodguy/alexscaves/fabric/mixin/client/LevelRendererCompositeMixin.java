package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACHologramTarget;
import com.github.alexmodguy.alexscaves.client.render.ACPostTarget;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Composites AC's off-screen targets (hologram, radiation glow, purple witch — see {@code ACHologramTarget} /
 * {@code ACPostTarget}) into {@code minecraft:main} after the level's frame graph has fully executed. NeoForge
 * does this from {@code RenderLevelStageEvent.AfterLevel}, which its patched {@code GameRenderer} posts right
 * after {@code LevelRenderer#render} returns — so a TAIL inject here is the same moment. Fabric's own
 * {@code LevelRenderEvents.END_MAIN} is NOT that moment: it fires inside the frame graph's main pass, and under
 * Fabulous graphics the transparency chain has not yet flattened its targets into main there, so a composite
 * from END_MAIN can draw under translucent terrain. Fast/Fancy never showed the defect (no chain), but the
 * composite belongs after the graph on every setting.
 */
@Mixin(LevelRenderer.class)
public class LevelRendererCompositeMixin {

    @Inject(method = "render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V",
            at = @At("TAIL"), require = 1)
    private void alexscaves$compositeAfterLevel(CallbackInfo ci) {
        ACHologramTarget.composite();
        ACPostTarget.compositeAll();
    }
}
