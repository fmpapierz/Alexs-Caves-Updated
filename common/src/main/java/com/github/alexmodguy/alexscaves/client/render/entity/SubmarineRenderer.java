package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SubmarineModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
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

public class SubmarineRenderer extends EntityRenderer<SubmarineEntity, EntityRenderState> {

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
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        SubmarineEntity entity = ACEntityRenderHelper.source(state, SubmarineEntity.class);
        if (entity == null) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        // BASIC port (STEP 5 "very complex" case): renders the main submarine model with its base hull texture,
        // damage overlay, buttons (sonar flash) and glow eyes, with the core transform + water rocking + setupAnim.
        // TODO(26.2-render, BASIC): the following extra layers from the 1.21.1 renderSubmarine are NOT yet ported and
        //   remain to be re-expressed via the submit pipeline / a custom Submarine render state:
        //     - passengers (rendered through the entity render dispatcher, with the release/blockRenderingEntity dance),
        //     - the water mask (MODEL.setupWaterMask + MODEL.getWaterMask()),
        //     - the floodlight cone (ACRenderTypes.getSubmarineLights + shine*Vertex raw VertexConsumer writes),
        //     - the first-person floodlights pass (renderSubFirstPerson, still stubbed below).
        // Was: bail out in first person with lights on, because a fullscreen post effect drew the sub instead via a
        // second pass. That post effect and its second pass are both unported, so bailing just made the submarine
        // vanish. Render it normally - the same path it already takes with the lights off.
        float partialTicks = ACEntityRenderHelper.partialTick();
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
        MODEL.setupAnim(entity, 0.0F, 0.0F, ageInTicks, 0.0F, 0.0F);
        // TODO(26.2-render, BASIC): passengers rendered here in the original (see class-level TODO).
        // full-bright light; the original used the caller-supplied lightIn (LevelRenderer.getLightColor, removed in 26.2).
        int light = 240;
        // Base hull.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(getSubmarineBaseTexture(entity)),
                MODEL, light, OverlayTexture.NO_OVERLAY, -1);
        // Damage overlay.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(getSubmarineDamageTexture(entity)),
                MODEL, light, OverlayTexture.NO_OVERLAY, -1);
        if (entity.getDamageLevel() <= 3) {
            // Buttons (sonar flash fades the alpha).
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_BUTTONS),
                    MODEL, light, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(entity.getSonarFlashAmount(partialTicks), 1.0F, 1.0F, 1.0F));
            if (entity.areLightsOn() && entity.isVehicle()) {
                // Glow eyes.
                ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_GLOW),
                        MODEL, light, OverlayTexture.NO_OVERLAY, -1);
            }
        }
        // TODO(26.2-render, BASIC): water mask still unported (see class-level TODO); water renders through the cabin.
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

    // Preserved for external callers (GameRendererMixin first-person floodlights pass). Body stubbed for compile-first.
    // TODO(26.2-render): MultiBufferSource was removed in 26.2; param widened to Object so the (separately-migrated)
    //   GameRendererMixin caller compiles. Retype to the real buffer/collector type when wiring the floodlights pass.
    public static void renderSubFirstPerson(SubmarineEntity entity, float partialTicks, PoseStack poseStack, Object source) {
        // TODO(26.2-render): first-person floodlights/submarine pass. Was:
        //   renderSubmarine(entity, partialTicks, poseStack, source,
        //                   LevelRenderer.getLightColor(entity.level(), entity.blockPosition()), false);
        //   LevelRenderer.getLightColor was removed in 26.2 - use LevelRenderer.getLightColor's replacement
        //   (light probe / LightCoordsUtil) when re-implementing.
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
}
