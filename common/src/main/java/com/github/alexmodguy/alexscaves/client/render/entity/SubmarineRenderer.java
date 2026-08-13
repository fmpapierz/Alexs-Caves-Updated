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
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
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

    /**
     * True only while {@link #renderSubFirstPerson} is driving the cabin composite, so {@link #submit} can tell
     * the two passes apart. It reproduces the 1.21.1 split exactly: {@code render()} drew nothing at all when the
     * camera was inside a lit submarine, and {@code renderSubFirstPerson} then drew it with {@code maskWater}
     * false and the floodlight cone suppressed.
     */
    private static boolean compositePass;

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
        if (!compositePass) {
            // The level pass draws nothing when the camera is inside a lit submarine: renderSubFirstPerson
            // composites the cabin over the finished first-person view instead, which is what puts it in front
            // of the water and the fog. Bailing before super.submit matches the 1.21.1 render(), which skipped
            // its super.render(...) in this mode too -- you cannot see your own vehicle's name tag from inside.
            if (entity != null && isFirstPersonFloodlightsMode(entity)) {
                return;
            }
            // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
            super.submit(state, poseStack, submitNodeCollector, camera);
        }
        if (entity == null) {
            return;
        }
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
        // The composite pass skips it, as the 1.21.1 maskWater=false call did: it runs after the level's depth
        // buffer has already been cleared for the hand pass, so there is no ocean left to mask.
        if (!compositePass) {
            AdvancedModelBox waterMask = MODEL.getWaterMask();
            submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getSubmarineMask(), (pose, vertexConsumer) -> {
                MODEL.setupWaterMask(entity, partialTicks);
                PoseStack ps = new PoseStack();
                ps.last().set(pose);
                waterMask.render(ps, vertexConsumer, light, OverlayTexture.NO_OVERLAY, -1);
            });
        }
        // The original guarded the cone with !isFirstPersonFloodlightsMode, i.e. never drew it from inside; with
        // the bail-out above restored, the only pass that reaches here in that mode is the composite.
        if (!compositePass && entity.areLightsOn() && entity.isVehicle()) {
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
     * The cabin composite: the second draw the 1.21.1 renderer did from {@code GameRenderer.renderLevel} when the
     * camera was inside a lit submarine, so the hull appeared ON TOP of the finished first-person view instead of
     * being fogged, tinted by the water or clipped by the near plane.
     *
     * <p>This was written off as needing "a level-render submit hook 26.2 does not expose". It does expose one:
     * {@code GameRenderer.handAndScreenSubmitNodeStorage} is an ordinary {@code SubmitNodeCollector} that lives
     * exactly here in the frame -- both {@code renderItemInHand} and {@code ScreenEffectRenderer} submit into it,
     * and {@code renderLevel} flushes it through {@code FeatureRenderDispatcher.renderAllFeatures}. It is fed
     * from {@code GameRendererMixin}, after the hand pass, where the depth buffer has just been cleared and the
     * HUD's 3D projection is bound -- which is precisely the "on top of everything" the original wanted.</p>
     *
     * <p>Rather than duplicate the draw, this re-extracts the submarine and runs it back through the ordinary
     * renderer with {@link #compositePass} set, so passengers, damage stage, sonar flash and glow all stay in one
     * place. The dispatcher's own offset is nulled because the caller has already positioned the pose stack at
     * the submarine, exactly as {@code ACNestedEntityRenderer.extract} does for a nested entity.</p>
     */
    public static void renderSubFirstPerson(SubmarineEntity entity, float partialTicks, PoseStack poseStack,
                                            SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.extractEntity(entity, partialTicks);
        state.passengerOffset = null;
        // EntityRenderDispatcher#submit draws three things around the renderer itself that the 1.21.1 composite
        // never did, because that called renderSubmarine directly rather than going through the dispatcher.
        // Left alone they would all land in the middle of the first-person view: the shadow blob (shadowRadius
        // is 1.0F on this renderer) hanging in mid-air, the burning overlay, and the name tag.
        state.shadowPieces.clear();
        state.displayFireAnimation = false;
        state.nameTag = null;
        compositePass = true;
        try {
            dispatcher.submit(state, camera, 0.0D, 0.0D, 0.0D, poseStack, submitNodeCollector);
        } finally {
            compositePass = false;
        }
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
