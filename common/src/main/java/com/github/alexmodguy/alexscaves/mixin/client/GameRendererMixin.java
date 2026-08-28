package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    // 26.2: 'darkenWorldAmount' is now 'bossOverlayWorldDarkening'. It plays the identical role: vanilla
    // snapshots the previous value into bossOverlayWorldDarkeningO at the top of tick(), and extractCamera()
    // feeds bossOverlayWorldDarkening(partialTick) (the lerp of the two) into FogRenderer#setupFog, exactly
    // as 1.21.1 fed getDarkenWorldAmount(partialTick) into FogRenderer#setupColor. Bumping the field at the
    // TAIL of tick() — after vanilla has taken its snapshot and applied its own decay — therefore darkens
    // the nuke sky the same way it always did.
    @Shadow
    private float bossOverlayWorldDarkening;

    @Inject(
            method = {"Lnet/minecraft/client/renderer/GameRenderer;tick()V"},
            remap = true,
            at = @At(value = "TAIL")
    )
    public void ac_tick(CallbackInfo ci) {
        if (((ClientProxy) AlexsCaves.PROXY).renderNukeSkyDarkFor > 0 && bossOverlayWorldDarkening < 1.0F) {
            bossOverlayWorldDarkening = Math.min(bossOverlayWorldDarkening + 0.3F, 1.0F);
        }
    }

    // render(DeltaTracker, Z)V still exists in 26.2.
    // The 1.21.1 anchor was the static Lighting.setupFor3DItems(); in 26.2 Lighting is instance-based and
    // GameRenderer#render calls this.lighting().setupFor(Lighting.Entry.ITEMS_3D) at the same spot — the one
    // and only setupFor call in this method, sitting between the level pass and this.guiRenderer.render().
    // Injecting AFTER it keeps preScreenRender exactly where it used to be: post level, pre HUD/screen, so
    // the full-screen flash/possession overlays still draw underneath the HUD.
    @Inject(
            method = {"Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"},
            remap = true,
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/Lighting;setupFor(Lcom/mojang/blaze3d/platform/Lighting$Entry;)V",
                    shift = At.Shift.AFTER
            )
    )
    public void ac_render(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        ((ClientProxy) AlexsCaves.PROXY).preScreenRender(partialTick);
    }

}
