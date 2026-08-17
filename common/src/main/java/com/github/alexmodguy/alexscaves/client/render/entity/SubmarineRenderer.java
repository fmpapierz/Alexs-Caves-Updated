package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.model.AdvancedModelBox;
import com.github.alexmodguy.alexscaves.client.model.SubmarineModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public class SubmarineRenderer extends EntityRenderer<SubmarineEntity, SubmarineRenderer.RenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine.png");
    private static final Identifier TEXTURE_EXPOSED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_exposed.png");
    private static final Identifier TEXTURE_WEATHERED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_weathered.png");
    private static final Identifier TEXTURE_OXIDIZED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_oxidized.png");
    private static final Identifier TEXTURE_NEW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_new.png");
    private static final Identifier TEXTURE_LOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_low.png");
    private static final Identifier TEXTURE_MEDIUM = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_medium.png");
    private static final Identifier TEXTURE_HIGH = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_high.png");
    private static final Identifier TEXTURE_CRITICAL = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_critical.png");
    private static final Identifier TEXTURE_BUTTONS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_buttons.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/submarine/submarine_glow.png");
    private static SubmarineModel MODEL = new SubmarineModel();
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0D) / 2.0D);

    public SubmarineRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.0F;
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(SubmarineEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.passengers.clear();
        for (Entity passenger : entity.getPassengers()) {
            ACNestedEntityRenderer.Nested nested = ACNestedEntityRenderer.extractNested(passenger, partialTicks);
            if (nested != null) {
                state.passengers.add(nested);
            }
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        SubmarineEntity entity = ACEntityRenderHelper.source(state, SubmarineEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        // The 1.21.1 renderer bailed out in first person with the lights on, because a fullscreen post effect
        // drew the submarine instead via a second pass (renderSubFirstPerson). That second pass has no 26.2
        // equivalent yet — see the note on renderSubFirstPerson — so bailing would just make the submarine
        // vanish. It renders here in every camera mode instead, the same path it already took with the lights
        // off, which is also why the floodlight cone below has lost the original's !isFirstPersonFloodlightsMode
        // guard.
        float partialTicks = ACEntityRenderHelper.partialTick(state);
        float ageInTicks = entity.tickCount + partialTicks;
        float submarineYaw = entity.getViewYRot(partialTicks);
        float submarinePitch = entity.getViewXRot(partialTicks);
        poseStack.pushPose();
        poseStack.translate(0.0D, 1.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - submarineYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.mulPose(Axis.XN.rotationDegrees(submarinePitch));
        if (entity.getWaterHeight() > 0 && entity.getWaterHeight() < 1.6F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees((float) (Math.sin(ageInTicks * 0.1F) * 0.5F)));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) (Math.sin(ageInTicks * 0.1F + 1.3F) * 0.5F)));
        }
        poseStack.pushPose();
        // MODEL is a shared static and submitCustomGeometry defers the draw, so the pose is re-applied inside
        // each draw rather than once here — otherwise two submarines in view both take the last one's pose.
        Runnable poseModel = () -> MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        int light = state.lightCoords;
        for (ACNestedEntityRenderer.Nested passenger : state.passengers) {
            poseStack.pushPose();
            poseStack.translate(0, 0.65F, -0.75F);
            poseStack.mulPose(Axis.XN.rotationDegrees(180F));
            poseStack.mulPose(Axis.YN.rotationDegrees(360 - submarineYaw));
            passenger.submit(poseStack, submitNodeCollector);
            poseStack.popPose();
        }
        // Base hull.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(getSubmarineBaseTexture(entity)),
                MODEL, light, OverlayTexture.NO_OVERLAY, -1, poseModel);
        // Damage overlay.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(getSubmarineDamageTexture(entity)),
                MODEL, light, OverlayTexture.NO_OVERLAY, -1, poseModel);
        if (entity.getDamageLevel() <= 3) {
            // Buttons (sonar flash fades the alpha).
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_BUTTONS),
                    MODEL, light, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(entity.getSonarFlashAmount(partialTicks), 1.0F, 1.0F, 1.0F), poseModel);
            if (entity.areLightsOn() && entity.isVehicle()) {
                // Glow eyes.
                ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_GLOW),
                        MODEL, light, OverlayTexture.NO_OVERLAY, -1, poseModel);
            }
        }
        // The water mask writes depth only, so the ocean does not draw through the cabin windows. It is one box,
        // not the whole model, and — like every Citadel draw — has to be posed inside the deferred lambda.
        AdvancedModelBox waterMask = MODEL.getWaterMask();
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getSubmarineMask(), (pose, vertexConsumer) -> {
            MODEL.setupWaterMask(entity, partialTicks);
            PoseStack ps = new PoseStack();
            ps.last().set(pose);
            waterMask.render(ps, vertexConsumer, light, OverlayTexture.NO_OVERLAY, -1);
        });
        if (entity.areLightsOn() && entity.isVehicle()) {
            Entity first = entity.getFirstPassenger();
            float xRot = 0;
            float yRot = 0;
            if (first instanceof Player firstPlayer) {
                float headYaw = firstPlayer.yHeadRotO + (firstPlayer.getYHeadRot() - firstPlayer.yHeadRotO) * partialTicks;
                xRot = firstPlayer.getViewXRot(partialTicks) + submarinePitch;
                yRot = Mth.approachDegrees(submarineYaw, headYaw, 60);
            }
            final float length = 4.5F;
            final float width = 0.45F;
            poseStack.pushPose();
            poseStack.translate(0, 0.75F, -2.4F);
            poseStack.mulPose(Axis.YN.rotationDegrees(submarineYaw));
            poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
            poseStack.mulPose(Axis.XN.rotationDegrees(90 - xRot));
            poseStack.scale(3, 1, 1);
            poseStack.translate(0, -1, 0F);
            // submarine_lights is POSITION_COLOR, so the original's uv/overlay/uv2/normal calls were already no-ops
            // (BufferBuilder returns -1 for elements absent from the format) and are dropped rather than lost.
            submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getSubmarineLights(), (pose, vertexConsumer) -> {
                vertexConsumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(255, 255, 255, 255);
                vertexConsumer.addVertex(pose, -HALF_SQRT_3 * width, length, 0.0F).setColor(200, 235, 255, 0);
                vertexConsumer.addVertex(pose, HALF_SQRT_3 * width, length, 0.0F).setColor(200, 235, 255, 0);
                vertexConsumer.addVertex(pose, -HALF_SQRT_3 * width, length, 0.0F).setColor(200, 235, 255, 0);
            });
            poseStack.popPose();
        }
        poseStack.popPose();
        poseStack.popPose();
    }

    public static boolean isFirstPersonFloodlightsMode(SubmarineEntity entity) {
        Entity player = Minecraft.getInstance().getCameraEntity();
        return player.isPassengerOfSameVehicle(entity) && Minecraft.getInstance().options.getCameraType().isFirstPerson() && entity.areLightsOn();
    }

    /**
     * NOTE(26.2-render): the 1.21.1 renderer drew the submarine a SECOND time from {@code GameRenderer.renderLevel}
     * when the camera was inside it with the lights on, so the cabin could be composited over the first-person
     * view. That pass cannot be rebuilt as-is: it needs a {@code MultiBufferSource} at a point in
     * {@code GameRenderer.renderLevel} where 26.2 offers no {@code SubmitNodeCollector} — the level's collector
     * is owned by {@code LevelRenderer} and is closed by then.
     *
     * <p>It is also no longer needed for the submarine to be visible: {@link #submit} has dropped the
     * first-person bail-out, so the ordinary entity pass draws the hull and the floodlight cone in every camera
     * mode. What is lost is only that the original composited the cabin ON TOP of everything else. If that look
     * is wanted back, the hook to build is a level-render submit hook, not this method.</p>
     */
    public static void renderSubFirstPerson(SubmarineEntity entity, float partialTicks, PoseStack poseStack, Object source) {
    }

    private static Identifier getSubmarineDamageTexture(SubmarineEntity entity) {
        switch (entity.getDamageLevel()) {
            case 0:
                return TEXTURE_NEW;
            case 1:
                return TEXTURE_LOW;
            case 2:
                return TEXTURE_MEDIUM;
            case 3:
                return TEXTURE_HIGH;
            case 4:
                return TEXTURE_CRITICAL;
        }
        return TEXTURE_NEW;
    }

    private static Identifier getSubmarineBaseTexture(SubmarineEntity entity) {
        switch (entity.getOxidizationLevel()) {
            case 0:
                return TEXTURE;
            case 1:
                return TEXTURE_EXPOSED;
            case 2:
                return TEXTURE_WEATHERED;
            case 3:
                return TEXTURE_OXIDIZED;
        }
        return TEXTURE;
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends EntityRenderState {
        public final List<ACNestedEntityRenderer.Nested> passengers = new ArrayList<>();
    }
}
