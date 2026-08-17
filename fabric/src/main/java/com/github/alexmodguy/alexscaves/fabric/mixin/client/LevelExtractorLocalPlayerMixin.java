package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws your own body while the camera is parented onto something else — the Watcher during a possession, and
 * the thrown Beholder Eye.
 *
 * <p>Vanilla's extract pass drops the {@link LocalPlayer} outright unless it IS the camera entity — the clause
 * {@code (!(entity instanceof LocalPlayer) || camera.entity() == entity)} in
 * {@code LevelExtractor#extractVisibleEntities}. <b>NeoForge has patched that clause since long before
 * 1.21.1</b>, adding {@code || (entity == minecraft.player && !minecraft.player.isSpectator())} with the comment
 * "Neo: render local player entity when it is not the camera entity" — on {@code LevelRenderer} in 21.1.x and on
 * {@code LevelExtractor} here in 26.2.</p>
 *
 * <p>Alex's Caves shipped NeoForge-only on 1.21.1 and silently relied on that patch. It is load-bearing for the
 * Watcher: {@code ClientProxy#setRenderViewEntity} moves the camera to the Watcher and forces first person, and
 * the whole scare is watching your own body while the Watcher closes on it. On Fabric the unpatched clause holds,
 * the player is never extracted, and possession shows an empty room — reported in game as "on Fabric I could
 * never see my player model, on NeoForge I do". NeoForge is the correct one.</p>
 *
 * <p>Appends the player after the loop under exactly NeoForge's predicate rather than rewriting the condition, so
 * both loaders extract the identical set: the same visibility gate, the same spectator exclusion, and the
 * camera-entity case skipped because vanilla's own loop already handled it.</p>
 */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorLocalPlayerMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    public abstract boolean isEntityVisible(net.minecraft.world.entity.Entity entity, Frustum frustum, double camX, double camY, double camZ);

    @Shadow
    protected abstract EntityRenderState extractEntity(net.minecraft.world.entity.Entity entity, float partialTickTime);

    @Inject(
            method = "extractVisibleEntities(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/renderer/state/level/LevelRenderState;)V",
            at = @At("TAIL"),
            require = 1
    )
    private void ac_extractLocalPlayerWhenNotCamera(Camera camera, Frustum frustum, DeltaTracker deltaTracker,
                                                    LevelRenderState output, CallbackInfo ci) {
        LocalPlayer player = this.minecraft.player;
        if (player == null || player.isSpectator() || camera.entity() == player) {
            // camera.entity() == player is vanilla's own case: the loop already extracted (or correctly skipped) it.
            return;
        }
        net.minecraft.world.phys.Vec3 camPos = camera.position();
        if (!this.isEntityVisible(player, frustum, camPos.x, camPos.y, camPos.z)) {
            return;
        }
        if (player.tickCount == 0) {
            player.xOld = player.getX();
            player.yOld = player.getY();
            player.zOld = player.getZ();
        }
        output.entityRenderStates.add(this.extractEntity(player, deltaTracker.getGameTimeDeltaPartialTick(true)));
    }
}
