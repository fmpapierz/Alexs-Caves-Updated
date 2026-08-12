package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ForsakenModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.ForsakenHeldMobLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.ForsakenEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;

public class ForsakenRenderer extends MobRenderer<ForsakenEntity, ForsakenRenderer.RenderState, ForsakenModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/forsaken.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/forsaken_eyes.png");

    private static final Identifier TEXTURE_DARKNESS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/forsaken_darkness.png");

    private static final HashMap<Integer, Vec3> mouthParticlePositions = new HashMap<>();

    public ForsakenRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new ForsakenModel(), 1.15F);
        this.addLayer(new LayerGlow());
        this.addLayer(new ForsakenHeldMobLayer(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    /**
     * NOTE(26.2-render): dead in 26.2 -- nothing in the tree calls this any more. Pre-26.2 a
     * {@code RenderLevelStageEvent} handler in ClientEvents called it once per frame to empty the map before the
     * entity pass refilled it; 26.2 has no equivalent level hook, and the mouth position is now written per
     * entity from {@link #submit}. The only behavioural difference is that a forsaken which stops being
     * rendered keeps its last mouth offset instead of reverting to null, which the particles below tolerate
     * (they add the offset to the entity's live position). Kept, not deleted, so a later ClientEvents pass can
     * re-wire the per-frame clear if it is wanted back.
     */
    public static void renderEntireBatch(LevelRenderer levelRenderer, PoseStack poseStack, int renderTick, Camera camera, float partialTick) {
        mouthParticlePositions.clear();
    }

    @Override
    public void extractRenderState(ForsakenEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entityId = entity.getId();
        state.darknessAmount = entity.getDarknessAmount(partialTicks);
        Entity heldMob = entity.getHeldMob();
        state.heldMob = ACNestedEntityRenderer.extractNested(heldMob, partialTicks);
        // The original read the held mob's own interpolated body yaw, and left it at 0 for a non-living mob.
        state.heldMobBodyRot = heldMob instanceof LivingEntity living
                ? living.yBodyRotO + (living.yBodyRot - living.yBodyRotO) * partialTicks
                : 0.0F;
        state.heldMobAnimationIntensity = ACMath.cullAnimationTick(entity.getAnimationTick(), 1F, entity.getAnimation(), partialTicks, 25, 30) * 0.75F;
        state.heldMobRightHand = entity.getAnimation() == ForsakenEntity.ANIMATION_RIGHT_PICKUP;
    }

    /**
     * The mouth position is read off the posed model, so it can only be taken once the model has been animated
     * for this entity -- {@code LivingEntityRenderer#submit} calls {@code model.setupAnim(state)} just before the
     * layer pass, which is the same point the 1.21.1 code reached after {@code super.render(...)}. Taking it in
     * {@code extractRenderState} instead would sample whichever forsaken was posed last.
     */
    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        mouthParticlePositions.put(state.entityId, this.model.getMouthPosition(Vec3.ZERO));
    }

    public static Vec3 getMouthPositionFor(int entityId) {
        return mouthParticlePositions.get(entityId);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends LivingEntityRenderState {
        public int entityId = -1;
        public float darknessAmount;
        public @Nullable ACNestedEntityRenderer.Nested heldMob;
        public float heldMobBodyRot;
        public float heldMobAnimationIntensity;
        public boolean heldMobRightHand;
    }

    class LayerGlow extends RenderLayer<RenderState, ForsakenModel> {

        public LayerGlow() {
            super(ForsakenRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            ForsakenModel model = this.getParentModel();
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(TEXTURE_DARKNESS),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, state.darknessAmount));
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYES),
                    model, state, lightCoords, -1);
        }
    }
}
