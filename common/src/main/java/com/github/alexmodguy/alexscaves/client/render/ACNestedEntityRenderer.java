package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.model.basic.BasicEntityModel;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Renders one entity nested inside another renderer's pass — riders on a mount, a mob held in a jaw or a
 * hand, the entity projected inside the Notor's hologram.
 *
 * <p>26.2 split this in two. The nested entity's render state must be built during the parent's
 * {@code extractRenderState} ({@link #extract}), because that is the only place the source entity is in
 * hand; it is then drawn from {@code submit} ({@link #submit}). Vanilla's {@code TrialSpawnerRenderer} does
 * exactly this for its display entity, and {@code EntityRenderDispatcher#createRenderState} allocates a
 * fresh state per call, so nesting cannot clobber the level pass's own state for that entity.</p>
 *
 * <p>{@code EntityRenderDispatcher#submit} needs a {@link CameraRenderState}, which vanilla hands only to
 * {@code EntityRenderer#submit} — never to a {@code RenderLayer}. {@code EntityRenderDispatcherCameraMixin}
 * captures it for the duration of the level's entity pass so layers can reach it here.</p>
 */
public final class ACNestedEntityRenderer {

    private static @Nullable CameraRenderState currentCamera;

    private ACNestedEntityRenderer() {
    }

    /** Called by EntityRenderDispatcherCameraMixin at the head of every entity submit. */
    public static void setCurrentCamera(CameraRenderState camera) {
        currentCamera = camera;
    }

    public static @Nullable CameraRenderState currentCamera() {
        return currentCamera;
    }

    /**
     * Builds a render state for {@code entity} during the parent's extract pass. Store the result on the
     * parent's render state and pass it back to {@link #submit}. Returns null for a null entity so callers
     * can extract unconditionally.
     */
    public static @Nullable EntityRenderState extract(@Nullable Entity entity, float partialTicks) {
        if (entity == null) {
            return null;
        }
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, partialTicks);
        // Nested draws are positioned by the parent's PoseStack; the dispatcher would otherwise offset them
        // again by the entity's own render offset, which for most entities is zero but not for all.
        state.passengerOffset = null;
        return state;
    }

    /** As {@link #extract}, but forces the nested entity to inherit the parent's light so it is not lit from its own (interior) block position. */
    public static @Nullable EntityRenderState extract(@Nullable Entity entity, float partialTicks, int lightCoords) {
        EntityRenderState state = extract(entity, partialTicks);
        if (state != null) {
            state.lightCoords = lightCoords;
        }
        return state;
    }

    /**
     * Draws a state produced by {@link #extract} at the current {@code poseStack}. No-op if there is nothing
     * to draw.
     *
     * <p>The level pass renders passengers and held mobs itself, at the position the server put them, so
     * drawing one here would double it. The entity is therefore released from {@link ClientProxy#blockedEntityRenders}
     * for the duration of this draw and blocked again afterwards; {@code EntityRenderDispatcherCameraMixin}
     * cancels the level pass's own draw and consumes the block, exactly as the 1.21.1 {@code RenderLivingEvent.Pre}
     * handler did. The block is one-shot, so an entity that stops being carried becomes visible again on the
     * very next frame.</p>
     */
    public static void submit(@Nullable EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        CameraRenderState camera = currentCamera;
        if (state == null || camera == null) {
            return;
        }
        Entity source = state instanceof ACRenderStateSourceEntity src ? src.ac_getSourceEntityRaw() : null;
        UUID id = source == null ? null : source.getUUID();
        if (id != null) {
            ClientProxy.blockedEntityRenders.remove(id);
        }
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.submit(state, camera, 0.0D, 0.0D, 0.0D, poseStack, submitNodeCollector);
        if (id != null) {
            ClientProxy.blockedEntityRenders.add(id);
        }
    }

    /**
     * Submits an arbitrary entity's model with a render type of the caller's choosing — what the hologram and
     * possession effects need, since they replace the model's own render type. Handles both kinds of model:
     * a Citadel model has to go through custom geometry (its vanilla root is empty), and because that defers,
     * its pose is applied at draw time. {@code beforeRender}/{@code afterRender} run around the Citadel draw
     * for per-draw model flags; a vanilla model poses itself inside {@code submitModel} and ignores them.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void submitEntityModel(OrderedSubmitNodeCollector col, PoseStack poseStack, Model<?> model, EntityRenderState state,
                                         RenderType renderType, int light, int overlay, int color,
                                         @Nullable Runnable beforeRender, @Nullable Runnable afterRender) {
        if (model instanceof BasicEntityModel<?> citadelModel) {
            ACEntityRenderHelper.submit(col, poseStack, renderType, citadelModel, light, overlay, color, () -> {
                if (beforeRender != null) {
                    beforeRender.run();
                }
                ((EntityModel<EntityRenderState>) model).setupAnim(state);
            }, afterRender);
        } else {
            col.submitModel((Model) model, state, poseStack, renderType, light, overlay, color, null, EntityRenderState.NO_OUTLINE, null);
        }
    }

    /** True if this entity's own world draw should be skipped this frame because AC already drew it nested. Consumes the block. */
    public static boolean consumeBlockedRender(Entity entity) {
        return ClientProxy.blockedEntityRenders.remove(entity.getUUID());
    }

    /**
     * A nested entity's render state plus the few interpolated scalars the AC layers position it with, which
     * the vanilla render state does not carry (a {@code LivingEntityRenderState}'s {@code yRot} is the
     * head-minus-body difference, not the entity's yaw).
     */
    public static @Nullable Nested extractNested(@Nullable Entity entity, float partialTicks) {
        EntityRenderState state = extract(entity, partialTicks);
        return state == null ? null : new Nested(state, entity, partialTicks);
    }

    public static final class Nested {
        public final EntityRenderState state;
        /** Entity yaw, interpolated. */
        public final float yRot;
        /** Body yaw for living entities, else the entity yaw. */
        public final float yBodyRot;
        public final float bbWidth;
        public final float bbHeight;
        public final boolean firstPersonPlayer;

        private Nested(EntityRenderState state, Entity entity, float partialTicks) {
            this.state = state;
            this.yRot = entity.yRotO + (entity.getYRot() - entity.yRotO) * partialTicks;
            this.yBodyRot = entity instanceof LivingEntity living
                    ? living.yBodyRotO + (living.yBodyRot - living.yBodyRotO) * partialTicks
                    : this.yRot;
            this.bbWidth = entity.getBbWidth();
            this.bbHeight = entity.getBbHeight();
            this.firstPersonPlayer = AlexsCaves.PROXY.isFirstPersonPlayer(entity);
        }

        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
            if (!this.firstPersonPlayer) {
                ACNestedEntityRenderer.submit(this.state, poseStack, submitNodeCollector);
            }
        }
    }
}
