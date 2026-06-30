package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SubmarineModel;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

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
        super.submit(state, poseStack, submitNodeCollector, camera);
        // TODO(26.2-render): the world-space submarine drawing previously done here (renderSubmarine) is stubbed.
        //   Original 1.21.1 logic: if (!isFirstPersonFloodlightsMode(entity)) renderSubmarine(entity, pt, poseStack,
        //   source, light, maskWater=true). renderSubmarine drew the hull, damage overlay, buttons/glow eyes, water
        //   mask and floodlight cone, and rendered the passengers via the entity render dispatcher. All of this used
        //   MODEL.renderToBuffer(...) (now final/root-only) and RenderType.entityCutoutNoCull/entityTranslucent/eyes
        //   (moved to RenderTypes) plus direct VertexConsumer writes. Re-express against a custom Submarine render
        //   state and the SubmitNodeCollector pipeline in the runtime render pass.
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

    // TODO(26.2-render): renderSubmarine(SubmarineEntity, float, PoseStack, MultiBufferSource, int, boolean),
    //   renderPassenger(...), getSubmarineBaseTexture/getSubmarineDamageTexture, and the shine*Vertex floodlight-cone
    //   helpers from the 1.21.1 version were removed. They depended on the now-removed EntityRenderer.render(entity,...)
    //   entry point, MODEL.renderToBuffer, RenderType.* statics and LevelRenderer.getLightColor. Recover from VCS and
    //   re-express via SubmitNodeCollector when implementing real submarine rendering.

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
