package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.blockentity.HologramProjectorBlockEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 26.2 submit-pipeline rewrite. The pre-26.2 renderer batched all projectors into a level-render hook
 * (renderEntireBatch) so a Citadel post chain could composite a HOLOGRAM_OUTPUT buffer; the baked hologram
 * pipeline draws the effect per-geometry straight to main, so each projector now just submits from its own BER.
 * Non-player display entities (NotorRenderer.renderEntityInHologram) are still stubbed - those projectors show
 * only the light pad and cone.
 */
public class HologramProjectorBlockRenderer<T extends HologramProjectorBlockEntity> implements BlockEntityRenderer<T, HologramProjectorBlockRenderer.HologramProjectorRenderState> {

    private static final Map<UUID, PlayerInfo> playerInfo = new HashMap<>();

    /** Stable, non-zero stand-in entity id for the display entity (see extractDisplayEntity). */
    private static int displaySeedId(HologramProjectorBlockEntity projector) {
        int seed = projector.getBlockPos().hashCode();
        return seed == 0 ? 1 : seed;
    }

    private final PlayerModel playerModel;
    private final PlayerModel slimPlayerModel;

    public HologramProjectorBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
        this.playerModel = new PlayerModel(rendererDispatcherIn.bakeLayer(ModelLayers.PLAYER), false);
        this.slimPlayerModel = new PlayerModel(rendererDispatcherIn.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public HologramProjectorRenderState createRenderState() {
        return new HologramProjectorRenderState();
    }

    @Override
    public void extractRenderState(T projector, HologramProjectorRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(projector, state, partialTicks, cameraPos, breakProgress);
        state.switchAmount = projector.getSwitchAmount(partialTicks);
        state.rotation = projector.getRotation(partialTicks);
        state.ageInTicks = projector.tickCount + partialTicks;
        state.playerRender = projector.isPlayerRender() && projector.getLastPlayerUUID() != null;
        Entity holoEntity = projector.getDisplayEntity(Minecraft.getInstance().level);
        state.entityWidth = holoEntity == null ? 0.8F : holoEntity.getBbWidth();
        state.entityScale = holoEntity instanceof LivingEntity living ? living.getScale() : 1.0F;
        state.displayEntityState = null;
        state.displayModel = null;
        state.displayTexture = null;
        if (state.playerRender) {
            UUID uuid = projector.getLastPlayerUUID();
            PlayerInfo info = getPlayerInfo(uuid);
            state.slimPlayerModel = getPlayerSkinModel(info, uuid) == PlayerModelType.SLIM;
            state.playerSkinTexture = getPlayerSkinTextureLocation(info, uuid);
        } else {
            state.playerSkinTexture = null;
            extractDisplayEntity(projector, state, partialTicks);
        }
    }

    /**
     * Extracts the bound (non-player) display entity so submit() can draw it with the hologram type.
     * <p>
     * This has to happen here, not in submit(): submit() receives only the render state -- no BlockEntity, no
     * Level, no partialTick -- and {@code extractEntity} needs the live entity. The extracted state is stashed
     * on the render state and handed to submitModel, which defers setupAnim to draw time; nothing here may pose
     * the model or mutate the state afterwards.
     * <p>
     * Only {@link LivingEntityRenderer} exposes {@code getModel()}, and a Model is what drawing with a custom
     * RenderType needs -- so, exactly as the pre-26.2 original did, anything else (items, boats) shows the light
     * pad and cone but no figure.
     */
    private static void extractDisplayEntity(HologramProjectorBlockEntity projector, HologramProjectorRenderState state, float partialTicks) {
        Level level = projector.getLevel();
        if (level == null) {
            return;
        }
        Entity display = projector.getDisplayEntity(level);
        if (!(display instanceof LivingEntity living) || display.level() == null) {
            return;
        }
        // 26.2: Entity.getId() THROWS ("Tried to access entity ID before ID assignment") while the id is still
        // its default 0, and LivingEntityRenderer.extractRenderState always reaches it through
        // ItemModelResolver.updateForLiving, which uses it as the held-item model's random seed. The display
        // entity is loaded from NBT and never added to a level, so it is never assigned an id and EVERY extract
        // would throw -- confirmed in-game, and the per-frame throw was the lag. In 1.20 getId() just returned
        // the 0. Only the seed reads it (nothing looks this entity up by id, as it is not in the level), so any
        // stable non-zero value serves; derive it from the projector so the seed does not change per frame.
        display.setId(displaySeedId(projector));
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        // getRenderer is a plain map lookup and can return null; instanceof covers that too.
        if (!(dispatcher.getRenderer(display) instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) {
            return;
        }
        Model<?> model = livingRenderer.getModel();
        if (model == null) {
            return;
        }
        EntityRenderState extracted;
        try {
            extracted = dispatcher.extractEntity(display, partialTicks);
        } catch (Throwable throwable) {
            // extractEntity rethrows anything as a ReportedException -- a hard crash report, not a null. The
            // display entity is loaded from NBT and never added to the level or ticked, which is an input a
            // third-party renderer may not expect, so a failure here drops the figure instead of the game.
            return;
        }
        // A LivingEntityRenderer's state is always a LivingEntityRenderState (that is its S bound), but narrow
        // it explicitly rather than cast blind -- getTextureLocation and the rotation fields both need it.
        if (!(extracted instanceof LivingEntityRenderState livingState)) {
            return;
        }
        state.displayTexture = textureFor(livingRenderer, livingState);
        if (state.displayTexture == null) {
            return;
        }
        // The original zeroed the entity's own rotation fields and restored them afterwards; in 26.2 the
        // equivalent is to zero the extracted state, which is a copy and safe to edit before submitting.
        livingState.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        livingState.outlineColor = EntityRenderState.NO_OUTLINE;
        livingState.nameTag = null;
        livingState.scoreText = null;
        livingState.displayFireAnimation = false;
        livingState.shadowRadius = 0.0F;
        livingState.shadowPieces.clear();
        // The pre-26.2 code passed a constant ageInTicks of -0.1F to setupAnim, i.e. the hologram was
        // deliberately frozen. A never-ticked display entity is frozen anyway (tickCount stays 0); pinning it
        // makes that explicit rather than accidental.
        livingState.ageInTicks = 0.0F;
        livingState.bodyRot = 0.0F;
        livingState.yRot = 0.0F;
        livingState.xRot = 0.0F;
        livingState.walkAnimationPos = 0.0F;
        livingState.walkAnimationSpeed = 0.0F;
        state.displayEntityState = livingState;
        state.displayModel = model;
        state.displayEntityScale = living.getScale();
    }

    // The cast is unchecked but sound: the state came from the same dispatcher lookup that produced this
    // renderer, so it is exactly the S that getTextureLocation expects. A mismatched pair would only surface as
    // a ClassCastException at draw time, far from here.
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Nullable
    private static Identifier textureFor(LivingEntityRenderer<?, ?, ?> renderer, LivingEntityRenderState state) {
        try {
            return ((LivingEntityRenderer) renderer).getTextureLocation(state);
        } catch (Throwable throwable) {
            return null;
        }
    }

    @Override
    public void submit(HologramProjectorRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        float amount = state.switchAmount;
        float bob1 = (float) (Math.sin(state.ageInTicks * 0.05F + amount) * 0.1F);
        float bob2 = (float) (Math.cos(state.ageInTicks * 0.05F + amount) * 0.1F);
        float length = (1F + bob1) * amount;
        float width = (state.entityWidth + bob2) * amount * state.entityScale;
        float cameraY = camera.yRot;
        int padAlpha = (int) (amount * 150);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);

        // Light pad on top of the projector block.
        poseStack.pushPose();
        poseStack.translate(-0.5F, -0.235F, -0.5F);
        float padStart = 0.125F;
        float padEnd = 1.0F - padStart;
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getHologramLights(), (pose, vertexConsumer) -> {
            vertexConsumer.addVertex(pose, padStart, 0.0F, padEnd).setColor(220, 220, 255, padAlpha);
            vertexConsumer.addVertex(pose, padEnd, 0.0F, padEnd).setColor(220, 220, 255, padAlpha);
            vertexConsumer.addVertex(pose, padEnd, 0.0F, padStart).setColor(220, 220, 255, padAlpha);
            vertexConsumer.addVertex(pose, padStart, 0.0F, padStart).setColor(220, 220, 255, padAlpha);
        });
        poseStack.popPose();

        // Camera-facing light cone up to the hologram.
        poseStack.pushPose();
        poseStack.translate(0F, -0.2F, 0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - cameraY));
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getHologramLights(), (pose, vertexConsumer) -> {
            vertexConsumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(255, 255, 255, 230);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 0, 255, 0);
            vertexConsumer.addVertex(pose, ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 0, 255, 0);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 0, 255, 0);
        });
        if (state.playerRender && state.playerSkinTexture != null) {
            poseStack.pushPose();
            poseStack.scale(1, amount, 1);
            poseStack.translate(0, length + 1.5F, 0);
            poseStack.mulPose(Axis.YN.rotationDegrees(180 - cameraY + state.rotation));
            poseStack.scale(-1F, -1F, 1F);
            PlayerModel model = state.slimPlayerModel ? slimPlayerModel : playerModel;
            submitNodeCollector.submitModelPart(model.root(), poseStack, ACRenderTypes.getHologram(state.playerSkinTexture),
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null, -1, null);
            poseStack.popPose();
        } else if (state.displayEntityState != null && state.displayModel != null && state.displayTexture != null) {
            poseStack.pushPose();
            poseStack.scale(1, amount, 1);
            poseStack.translate(0, length + 1.5F, 0);
            poseStack.mulPose(Axis.YN.rotationDegrees(180 - cameraY + state.rotation));
            // As the original: flip onto the model's Y-down axis and apply the entity's own scale.
            float entityScale = state.displayEntityScale;
            poseStack.scale(-entityScale, -entityScale, entityScale);
            submitDisplayModel(submitNodeCollector, state, poseStack);
            poseStack.popPose();
        }
        poseStack.popPose();

        poseStack.popPose();
    }

    // Model and state are handed to submitModel as a matched pair from the same dispatcher lookup, so the
    // unchecked cast is sound; submitModel calls setupAnim(state) at DRAW time, which is why the state must not
    // be touched after this point. Deliberately NOT submitModelPart: that wraps the part in a Model.Simple whose
    // setupAnim is a no-op, so it would draw whatever pose the shared model happened to be left in by the real
    // entity's own render this frame.
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void submitDisplayModel(SubmitNodeCollector collector, HologramProjectorRenderState state, PoseStack poseStack) {
        collector.submitModel((Model) state.displayModel, state.displayEntityState, poseStack,
                ACRenderTypes.getHologram(state.displayTexture), LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, -1, null, EntityRenderState.NO_OUTLINE, null);
    }

    private static PlayerInfo getPlayerInfo(UUID uuid) {
        if (!playerInfo.containsKey(uuid)) {
            playerInfo.put(uuid, Minecraft.getInstance().getConnection().getPlayerInfo(uuid));
        }
        return playerInfo.get(uuid);
    }

    private static PlayerModelType getPlayerSkinModel(@Nullable PlayerInfo playerInfo, UUID uuid) {
        return playerInfo == null ? DefaultPlayerSkin.get(uuid).model() : playerInfo.getSkin().model();
    }

    private static Identifier getPlayerSkinTextureLocation(@Nullable PlayerInfo playerInfo, UUID uuid) {
        return playerInfo == null ? DefaultPlayerSkin.get(uuid).body().texturePath() : playerInfo.getSkin().body().texturePath();
    }

    public int getViewDistance() {
        return 128;
    }

    /**
     * Vanilla, both loaders. Puts the projector into ClientLevel's globally-rendered set (see
     * ClientLevel#onBlockEntityAdded), so it is still extracted when its own chunk section is culled.
     * BeaconRenderer does exactly this for the same reason: the drawn geometry leaves the block.
     */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box, and its default is the block's unit cube -- so the whole hologram vanished as soon as the
     * projector block itself left the view (looking at the hologram's own centre from close up did it).
     * 26.2 moved this off BlockEntity, which is why HologramProjectorBlockEntity#getRenderBoundingBox no longer
     * has any effect. Deliberately NOT annotated @Override: the method does not exist on Fabric, where this is
     * simply an unused method (vanilla does not frustum-test block entities here).
     */
    public AABB getRenderBoundingBox(T projector) {
        BlockPos pos = projector.getBlockPos();
        Entity display = projector.getLevel() == null ? null : projector.getDisplayEntity(projector.getLevel());
        double size = display == null ? 1.0D : Math.max(display.getBbWidth(), display.getBbHeight());
        double horizontal = Math.max(size, 1.0D);
        // The cone reaches ~1.3 above the block and the model sits on top of it, topping out near +3.3 for a
        // player; scale with the display entity so a large hologram is not clipped.
        return new AABB(pos.getX() - horizontal, pos.getY() - 1.0D, pos.getZ() - horizontal,
                pos.getX() + 1.0D + horizontal, pos.getY() + 4.0D + size, pos.getZ() + 1.0D + horizontal);
    }

    public static class HologramProjectorRenderState extends BlockEntityRenderState {
        public float switchAmount;
        public float rotation;
        public float ageInTicks;
        public boolean playerRender;
        public boolean slimPlayerModel;
        @Nullable
        public Identifier playerSkinTexture;
        public float entityWidth;
        public float entityScale;
        /** Non-player display entity, extracted in extractRenderState (submit() has no BlockEntity/Level). */
        @Nullable
        public EntityRenderState displayEntityState;
        @Nullable
        public Model<?> displayModel;
        @Nullable
        public Identifier displayTexture;
        public float displayEntityScale = 1.0F;
    }
}
