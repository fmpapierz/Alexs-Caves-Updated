package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.*;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.CaramelCubeEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.DeepOneMageEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.GummyBearEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.NotorEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;


public class NotorRenderer extends MobRenderer<NotorEntity, NotorRenderer.RenderState, NotorModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/notor.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/notor_glow.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/notor_eyes.png");

    public NotorRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new NotorModel(), 0.25F);
        this.addLayer(new NotorRenderer.LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public boolean shouldRender(NotorEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            if (entity.getBeamProgress(1.0F) > 0) {
                Vec3 vec3 = entity.position();
                Vec3 vec31 = entity.getBeamEndPosition(1.0F);
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec3.x, vec3.y, vec3.z));
            }
            return false;
        }
    }

    @Override
    protected void scale(RenderState state, PoseStack matrixStackIn) {
    }

    @Override
    public void extractRenderState(NotorEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.alive = entity.isAlive();
        state.beamProgress = entity.getBeamProgress(partialTicks);
        state.showingHologram = entity.showingHologram();
        state.hologramProgress = entity.getHologramProgress(partialTicks);
        state.hologramScanPos = entity.getBeamEndPosition(partialTicks);
        state.renderAt = entity.getPosition(partialTicks);
        state.viewVector = entity.getViewVector(1.0F);
        state.spin = state.ageInTicks * 3F;
        Entity hologramEntity = entity.getHologramEntity();
        state.beamWidth = hologramEntity == null ? 1.3F : hologramEntity.getBbHeight() / 2F;
        state.hologram = state.showingHologram ? extractHologram(hologramEntity, partialTicks) : null;
    }

    /**
     * Builds everything needed to draw one entity as a hologram: its renderer's model, the texture, and a
     * render state posed as the 1.21.1 code posed the live entity (rotations zeroed, animation frozen).
     *
     * <p>The original reflected over the target's renderer and mutated the ENTITY's rotation fields, restoring
     * them afterwards. 26.2's extracted state is a private copy, so it can simply be edited — the same trick
     * the hologram projector's block entity renderer already uses.</p>
     */
    private static @Nullable Hologram extractHologram(@Nullable Entity hologramEntity, float partialTicks) {
        if (!(hologramEntity instanceof LivingEntity living)) {
            return null;
        }
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(hologramEntity) instanceof LivingEntityRenderer<?, ?, ?> renderer)) {
            return null;
        }
        EntityRenderState extracted;
        try {
            extracted = dispatcher.extractEntity(hologramEntity, partialTicks);
        } catch (Throwable throwable) {
            return null;
        }
        if (!(extracted instanceof LivingEntityRenderState livingState)) {
            return null;
        }
        Model<?> model = renderer.getModel();
        if (model == null) {
            return null;
        }
        Identifier texture = textureFor(renderer, livingState);
        if (texture == null) {
            return null;
        }
        // The gummy bear shows its translucent shell, and the deep one mage its unlit skin, exactly as before.
        if (hologramEntity instanceof GummyBearEntity && renderer instanceof GummyBearRenderer gummyBearRenderer) {
            texture = gummyBearRenderer.getOutsideTextureLocation(livingState);
            model = GummyBearRenderer.OUTSIDE_MODEL;
        } else if (hologramEntity instanceof DeepOneMageEntity) {
            texture = DeepOneMageRenderer.TEXTURE;
        }
        livingState.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        livingState.outlineColor = EntityRenderState.NO_OUTLINE;
        livingState.nameTag = null;
        livingState.scoreText = null;
        livingState.displayFireAnimation = false;
        livingState.shadowRadius = 0.0F;
        livingState.shadowPieces.clear();
        // The original passed a constant ageInTicks of -0.1F with everything else zeroed: the hologram is a
        // deliberately frozen, front-facing pose rather than a live animation.
        livingState.ageInTicks = -0.1F;
        livingState.bodyRot = 0.0F;
        livingState.yRot = 0.0F;
        livingState.xRot = 0.0F;
        livingState.walkAnimationPos = 0.0F;
        livingState.walkAnimationSpeed = 0.0F;
        float caramelDrop = hologramEntity instanceof CaramelCubeEntity caramelCube
                ? (caramelCube.getSlimeSize() == 2 ? 4 : caramelCube.getSlimeSize() == 1 ? 2 : 1) * -0.25F : 0.0F;
        return new Hologram(model, livingState, texture, living.getScale(), caramelDrop,
                renderer instanceof LivingEntityRendererAccessor accessor ? accessor : null);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static @Nullable Identifier textureFor(LivingEntityRenderer<?, ?, ?> renderer, LivingEntityRenderState state) {
        try {
            return ((LivingEntityRenderer) renderer).getTextureLocation(state);
        } catch (Throwable throwable) {
            return null;
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (!state.alive) {
            return;
        }
        Vec3 renderAt = state.renderAt;
        Vec3 hologramScanPos = state.hologramScanPos;
        boolean scanning = !state.showingHologram;
        if (state.hologram != null && state.showingHologram && hologramScanPos != null) {
            PostEffectRegistry.renderEffectForNextTick(ClientProxy.HOLOGRAM_SHADER);
            poseStack.pushPose();
            poseStack.translate(hologramScanPos.x - renderAt.x, hologramScanPos.y - renderAt.y, hologramScanPos.z - renderAt.z);
            poseStack.scale(1F, state.hologramProgress, 1F);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.spin));
            submitHologram(state.hologram, poseStack, submitNodeCollector);
            poseStack.popPose();
        }
        if (hologramScanPos != null) {
            Vec3 eyeOffset = state.viewVector.scale(0.1F);
            Vec3 modelOffset = model.getChainPosition(Vec3.ZERO).add(eyeOffset);
            Vec3 toTranslate = hologramScanPos.subtract(renderAt.add(modelOffset));
            float yRot = ((float) Mth.atan2(toTranslate.x, toTranslate.z)) * 180.0F / (float) Math.PI;
            float xRot = -(float) (Mth.atan2(toTranslate.y, toTranslate.horizontalDistance()) * (double) (180F / (float) Math.PI));
            float length = (float) toTranslate.length() * state.beamProgress;
            float width = state.beamWidth;
            poseStack.pushPose();
            poseStack.translate(modelOffset.x, modelOffset.y, modelOffset.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(yRot - 90));
            poseStack.mulPose(Axis.ZN.rotationDegrees(xRot));
            poseStack.mulPose(Axis.ZN.rotationDegrees(90));
            if (scanning) {
                poseStack.mulPose(Axis.YN.rotationDegrees(90));
            }
            PostEffectRegistry.renderEffectForNextTick(ClientProxy.HOLOGRAM_SHADER);
            submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getHologramLights(), (pose, vertexConsumer) -> {
                vertexConsumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(255, 255, 255, 230);
                vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 0, 255, 0);
                vertexConsumer.addVertex(pose, ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 0, 255, 0);
                vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * width, length, 0.0F).setColor(0, 0, 255, 0);
            });
            poseStack.popPose();
        }
    }

    /** Draws one prepared hologram figure. Public so the entity can be projected from anywhere (see the hologram projector). */
    public static void submitHologram(Hologram hologram, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        PostEffectRegistry.renderEffectForNextTick(ClientProxy.HOLOGRAM_SHADER);
        poseStack.pushPose();
        float scale = hologram.entityScale();
        poseStack.scale(-scale, -scale, scale);
        if (hologram.scaleAccessor() != null) {
            hologram.scaleAccessor().ac_scaleForHologram(hologram.state(), poseStack);
        }
        poseStack.translate(0, hologram.yDrop(), 0);
        Model<?> model = hologram.model();
        ACNestedEntityRenderer.submitEntityModel(submitNodeCollector, poseStack, model, hologram.state(),
                ACRenderTypes.getHologram(hologram.texture()), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1,
                () -> setHologramModelFlags(model, true), () -> setHologramModelFlags(model, false));
        poseStack.popPose();
    }

    /**
     * The per-model flags the 1.21.1 hologram set around its draw so the figure stands upright and unburrowed
     * rather than mid-animation. They have to be toggled INSIDE the deferred draw: the models are shared
     * statics, and the real entity is drawing with them in the same frame.
     */
    private static void setHologramModelFlags(Model<?> model, boolean on) {
        // 1.21.1 also forced HumanoidModel.crouching off; 26.2 removed that field and drives crouching from
        // the render state's Pose instead, which the frozen hologram state already leaves as STANDING.
        if (model instanceof UnderzealotModel underzealotModel) {
            underzealotModel.noBurrowing = on;
        }
        if (model instanceof HullbreakerModel hullbreakerModel) {
            hullbreakerModel.straighten = on;
        }
        if (model instanceof SauropodBaseModel<?> sauropodBaseModel) {
            sauropodBaseModel.straighten = on;
        }
        if (model instanceof TremorzillaModel tremorzillaModel) {
            tremorzillaModel.straighten = on;
        }
        if (model instanceof GummyBearModel gummyBearModel) {
            gummyBearModel.ignoreColor = on;
        }
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    /** One entity prepared for projection as a hologram, built during the parent's extract pass. */
    public record Hologram(Model<?> model, LivingEntityRenderState state, Identifier texture, float entityScale,
                           float yDrop, @Nullable LivingEntityRendererAccessor scaleAccessor) {
    }

    public static class RenderState extends LivingEntityRenderState {
        public boolean alive;
        public boolean showingHologram;
        public float beamProgress;
        public float hologramProgress;
        public float beamWidth = 1.3F;
        public float spin;
        public Vec3 renderAt = Vec3.ZERO;
        public Vec3 viewVector = Vec3.ZERO;
        public @Nullable Vec3 hologramScanPos;
        public @Nullable Hologram hologram;
    }

    class LayerGlow extends RenderLayer<RenderState, NotorModel> {

        public LayerGlow() {
            super(NotorRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            NotorModel model = this.getParentModel();
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getGhostly(TEXTURE_GLOW),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1.0F));
            if (state.beamProgress > 0) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.HOLOGRAM_SHADER);
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getHologram(TEXTURE_EYES),
                        model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1.0F));
            } else {
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYES),
                        model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1.0F));
            }
        }
    }
}
