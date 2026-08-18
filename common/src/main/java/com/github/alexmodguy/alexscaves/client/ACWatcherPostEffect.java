package com.github.alexmodguy.alexscaves.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.mixin.client.GameRendererAccessor;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Drives the {@code alexscaves:watcher_perspective} full-screen post chain -- the "bubble" a Watcher
 * possession puts over the whole screen: a sharp centre inside a warm, quadratically growing blurred rim.
 * <p>
 * The chain itself is pure data. 26.2's ShaderManager discovers every {@code assets/<ns>/post_effect/*.json}
 * from the resource pack ({@code FileToIdConverter.json("post_effect")}) and PostChain#createPass builds the
 * RenderPipeline for each pass on the spot from the JSON's vertex_shader/fragment_shader/inputs/uniforms.
 * Nothing needs registering the way ACRenderTypes registers its own pipelines -- there is no mod hook to
 * call, and adding one would only duplicate what the loader already does.
 * <p>
 * The 1.21.1 driver was ClientEvents#postRenderStage(AFTER_SKY) calling GameRenderer#loadEffect. Both are
 * gone; this runs from {@code ACClientTickHandler}, which both loaders already tick.
 */
public final class ACWatcherPostEffect {

    /**
     * Id of the chain, which is the file's path under {@code post_effect/} -- NOT the old
     * {@code shaders/post/watcher_perspective.json} resource path the 1.21.1 loadEffect() took.
     */
    public static final Identifier WATCHER_PERSPECTIVE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "watcher_perspective");

    private ACWatcherPostEffect() {
    }

    /**
     * Re-asserts (or releases) the chain once per client tick.
     * <p>
     * The assert is unconditional rather than "set it only if it is not already ours", because vanilla
     * stomps it from three places we do not control and all three of them fire during a possession:
     * <ul>
     *   <li>{@code Minecraft#setCameraEntity} calls {@code GameRenderer#checkEntityPostEffect(entity)},
     *       which installs creeper/spider/invert by camera entity and {@code clearPostEffect()}s for
     *       anything else. A possession IS a camera-entity change, so the very act of starting one clears
     *       us; and a Watcher is none of those three types, so it will keep clearing us.</li>
     *   <li>{@code Minecraft#handleKeybinds} calls it again on every F5 that crosses the
     *       first-person/third-person boundary.</li>
     *   <li>{@code Minecraft#tick} clears any current effect once the level goes away.</li>
     * </ul>
     * A mixin on checkEntityPostEffect would be more precise but needs a new mixin class in both configs,
     * and would still have to special-case the F5 path. Re-asserting is two field writes on an object we
     * already have, it is idempotent, and it is self-healing: whatever clears us, we are back within one
     * tick. The one visible consequence is that the "toggle spectator shader effects" keybind
     * ({@code togglePostEffect}) cannot switch the bubble off for longer than a tick while possessed.
     * <p>
     * Releasing is deliberately narrow -- we only clear when the current effect is ours, so a pumpkin,
     * creeper, spider or spectator effect we did not install is never stomped on our way out.
     */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        GameRenderer gameRenderer = minecraft.gameRenderer;
        if (minecraft.level != null && shouldApply(minecraft)) {
            GameRendererAccessor accessor = (GameRendererAccessor) gameRenderer;
            accessor.setPostEffectId(WATCHER_PERSPECTIVE);
            accessor.setEffectActive(true);
        } else if (WATCHER_PERSPECTIVE.equals(gameRenderer.currentPostEffect())) {
            gameRenderer.clearPostEffect();
        }
    }

    /**
     * The 1.21.1 predicate verbatim: first-person possession, OR the Darkness Incarnate effect at any
     * camera type. Darkness Incarnate drove the same chain in 1.21.1 and is restored with it.
     */
    private static boolean shouldApply(Minecraft minecraft) {
        Entity cameraEntity = minecraft.getCameraEntity();
        if (cameraEntity == null) {
            return false;
        }
        if (cameraEntity instanceof PossessesCamera && minecraft.options.getCameraType().isFirstPerson()) {
            return true;
        }
        return cameraEntity instanceof LivingEntity afflicted
                && afflicted.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE);
    }
}
