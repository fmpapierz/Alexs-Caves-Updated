package com.github.alexmodguy.alexscaves.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource;
import com.github.alexmodguy.alexscaves.client.render.item.RaygunRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * NeoForge's bridge to the loader-agnostic client handlers in {@code :common}. Every body here is a
 * translator: it unpacks a NeoForge event into the shared call and packs the result back. The logic
 * lives in {@link com.github.alexmodguy.alexscaves.client.event.ACClientEventHandlers},
 * {@link ACClientEventHooks}, {@link ACClientTickHandler}, {@link ACHudHandler} and
 * {@link com.github.alexmodguy.alexscaves.client.fog.ACFogHandler}, so Fabric can drive the same code
 * from its own mixins.
 *
 * <p>The four render hooks that used to arrive here as Citadel events — magnetic rotation, hand posing,
 * splash text and glow outlines — now fire directly from AC's own mixins in {@code :common}
 * ({@code EntityRendererExtractMixin}, {@code LivingEntityRendererSetupRotationsMixin},
 * {@code HumanoidModelPoseArmMixin}, {@code SplashRendererMixin}), so both loaders share one dispatch path.
 */
public class ClientEvents {

    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/particle/teletor_trail.png");

    // AC's hologram draws into its own render target (see ACHologramTarget). Size/clear it and take main's
    // depth here -- after the opaque pass, before the translucent one the hologram's types draw in. This is
    // the same moment vanilla does its own copyDepthFrom for the translucent/itemEntity/particle targets.
    @SubscribeEvent
    public void hologramTargetBeginFrame(net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterOpaqueFeatures event) {
        com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.beginFrame();
        // Same moment, same reasons, for the radiation glow's and purple witch's buffers (see ACPostTarget).
        com.github.alexmodguy.alexscaves.client.render.ACPostTarget.beginFrameAll();
    }

    // Composite AFTER the whole level render, which is where vanilla blits its own entity-outline target from
    // (GameRenderer, after renderLevel returns). It has to be out here rather than inside the main pass: under
    // Fabulous graphics the transparency chain has not yet flattened its targets into main until this point.
    @SubscribeEvent
    public void hologramTargetComposite(net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterLevel event) {
        com.github.alexmodguy.alexscaves.client.render.ACHologramTarget.composite();
        com.github.alexmodguy.alexscaves.client.render.ACPostTarget.compositeAll();
    }

    // There is deliberately no RenderLivingEvent.Pre handler any more. The 1.21.1 one did two things:
    //   * skipped the world draw of an entity AC had already drawn nested (a rider, a held mob). That moved
    //     to EntityRenderDispatcherCameraMixin in :common, which cancels the dispatcher's own submit and
    //     consumes the block — see ACNestedEntityRenderer#submit.
    //   * called HeadRotationEntityAccessor#setMagnetHeadRotation, temporarily turning a magnetically
    //     attached mob's head so the model looked along the attachment face, undone in Post.
    //
    // NOTE(26.2-render): the magnet head rotation can no longer be driven from this event at all.
    // LivingEntityRenderer#extractRenderState resolves yHeadRotO/yHeadRot/xRot into state.bodyRot,
    // state.yRot and state.xRot, and Pre/Post now fire inside submit — after extraction — so mutating the
    // entity here changes nothing the model will read. It needs a HEAD/RETURN pair on
    // LivingEntityRenderer#extractRenderState (an addition to :common's LivingEntityRendererExtractMixin)
    // wrapping the super call with set/resetMagnetHeadRotation. That is a shared file, so it is not done
    // here; until it is, MagnetUtil#rotateHead has no caller and attached mobs' heads face their yaw.

    @SubscribeEvent
    public void postRenderLiving(RenderLivingEvent.Post<?, ?, ?> event) {
        LivingEntityRenderState renderState = event.getRenderState();
        // The source entity is stashed on every LivingEntityRenderState by :common's
        // LivingEntityRendererExtractMixin; 26.2's event carries only the state.
        LivingEntity entity = ((ACRenderStateSource) renderState).ac_getSourceEntity();
        if (entity == null) {
            return;
        }
        float partialTick = event.getPartialTick();
        // Third-person raygun beams. The first-person passes came from the removed postRenderStage handler;
        // see the note below.
        if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            RaygunRenderHelper.renderRaysFor(entity, entity.getPosition(partialTick), event.getPoseStack(),
                    event.getSubmitNodeCollector(), partialTick, false, 0);
        }
        if (entity.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE) && entity.isAlive()) {
            submitDarknessTrail(entity, renderState, event.getPoseStack(), event.getSubmitNodeCollector(),
                    partialTick);
        }
    }

    /**
     * The ribbon of shadow dragged behind an entity under Darkness Incarnate: a strip of quads through the
     * entity's last 60 recorded positions. The ring buffer behind it is filled by
     * {@link ACClientEventHooks#onEntityTickPost}, and this is its only reader.
     *
     * <p>The samples are all resolved before the submit: {@code submitCustomGeometry} defers its draw, so
     * nothing inside the callback may read state that can move between submit and draw. The pose stack is at
     * the entity's interpolated position — {@code RenderLivingEvent.Post} fires after the renderer pops its
     * own transform — which is the frame the original drew in, so the sample offsets carry over unchanged.</p>
     */
    private static void submitDarknessTrail(LivingEntity entity, LivingEntityRenderState renderState,
                                            PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                            float partialTick) {
        final int sampleSize = 60;
        Vec3 trailOffset = new Vec3(0, entity.getBbHeight() * 0.5F, 0);
        Vec3 origin = entity.getPosition(partialTick);
        // points[0] is the entity itself; points[n+1] is trail sample n, in entity-local space.
        Vec3[] points = new Vec3[sampleSize + 1];
        points[0] = trailOffset;
        for (int i = 0; i < sampleSize; i++) {
            points[i + 1] = AlexsCaves.PROXY.getDarknessTrailPosFor(entity, i + 5, partialTick)
                    .subtract(origin).add(trailOffset);
        }
        float trailHeight = entity.getBbHeight() * 0.8F;
        Vec3 topAngleVec = new Vec3(0, trailHeight, 0);
        Vec3 bottomAngleVec = new Vec3(0, -trailHeight, 0);
        float trailA = DarknessIncarnateEffect.getIntensity(entity, partialTick, 20F);
        int packedLightIn = renderState.lightCoords;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TRAIL_TEXTURE),
                (pose, vertexconsumer) -> {
                    Matrix4f matrix4f = pose.pose();
                    for (int samples = 0; samples < sampleSize; samples++) {
                        Vec3 draw1 = points[samples];
                        Vec3 draw2 = points[samples + 1];
                        float u1 = samples / (float) sampleSize;
                        float u2 = u1 + 1 / (float) sampleSize;
                        vertexconsumer.addVertex(matrix4f, (float) (draw1.x + bottomAngleVec.x),
                                        (float) (draw1.y + bottomAngleVec.y), (float) (draw1.z + bottomAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u1, 1F).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                        vertexconsumer.addVertex(matrix4f, (float) (draw2.x + bottomAngleVec.x),
                                        (float) (draw2.y + bottomAngleVec.y), (float) (draw2.z + bottomAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u2, 1F).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                        vertexconsumer.addVertex(matrix4f, (float) (draw2.x + topAngleVec.x),
                                        (float) (draw2.y + topAngleVec.y), (float) (draw2.z + topAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u2, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                        vertexconsumer.addVertex(matrix4f, (float) (draw1.x + topAngleVec.x),
                                        (float) (draw1.y + topAngleVec.y), (float) (draw1.z + topAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u1, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                    }
                });
    }

    // NOTE(26.2-render): the 1.21.1 postRenderStage(RenderLevelStageEvent) handler is gone and only part of
    // what it did still has anywhere to go. RenderLevelStageEvent is abstract in 26.2 and fires as distinct
    // subclasses (AfterSky, AfterOpaqueBlocks, AfterTranslucentBlocks, ...), so the base class cannot be
    // @SubscribeEvent'd — and none of the subclasses carries a SubmitNodeCollector, so they cannot draw at
    // all; NeoForge routes level-space geometry through SubmitCustomGeometryEvent instead. Its three jobs:
    //   * The Ambersol / hologram-projector / Corrodent / Licowitch batch draws are DONE. All four moved to
    //     per-instance submits in their own renderers and renderEntireBatch was deleted with the static maps
    //     it walked; nothing is missing here.
    //   * The first-person raygun beams (RaygunRenderHelper.renderRaysFor from the camera position, pass 2 at
    //     AFTER_SKY and pass 1 at AFTER_ENTITIES) belong on SubmitCustomGeometryEvent. Not wired up, because
    //     RaygunRenderHelper#renderRay is itself still a stub, and with a single submit point the pass
    //     ordering that used to come from the two render stages has to come from the render types instead —
    //     a decision for whoever finishes that helper.
    //   * The watcher full-screen post effect is DONE and no longer lives here at all. Its chain is migrated
    //     to assets/alexscaves/post_effect/watcher_perspective.json (26.2 format, two minecraft:post/box_blur
    //     passes standing in for the two citadel:blur ones) and it is driven from :common by
    //     ACWatcherPostEffect, ticked by ACClientTickHandler on both loaders. GameRenderer#loadEffect is
    //     indeed gone, but nothing is blocked: 26.2 selects a chain by writing GameRenderer's postEffectId /
    //     effectActive, which :common reaches through the already-registered GameRendererAccessor, and the
    //     chain JSON itself needs no registration -- ShaderManager discovers post_effect/*.json from the
    //     resource pack. THREE files are still left at assets/alexscaves/shaders/post/*.json in the pre-26.2
    //     format, and they are not all the same kind of leftover: submarine_light.json and sugar_rush.json are
    //     genuinely UNPORTED chains (watcher_perspective is the worked example to copy for both), while
    //     sepia.json is DEAD rather than unported -- the book GUI's sepia pass became a render type,
    //     ACRenderTypes.getBookWidget(texture, sepia), so nothing will ever load that chain again.

    @SubscribeEvent
    public void computeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Entity player = Minecraft.getInstance().getCameraEntity();
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (player instanceof PossessesCamera) {
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        }
        // Screen shake and the detached-camera pushback live in CameraMixin: this event fires from
        // Camera.alignWithEntity before the setPosition()/move() that would overwrite them.
        if (ACCameraHooks.shouldRoll(player)) {
            event.setRoll(ACCameraHooks.computeRoll(player, partialTick));
        }
    }

    @SubscribeEvent
    public void clientLivingTick(EntityTickEvent.Post event) {
        ACClientEventHooks.onEntityTickPost(event.getEntity());
    }

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (ACClientEventHooks.shouldCancelHandRender()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPreRenderGuiOverlay(RenderGuiLayerEvent.Pre event) {
        // CONTEXTUAL_INFO_BAR_BACKGROUND as well as the bar: 1.21.1 cancelled EXPERIENCE_BAR outright, but 26.2
        // split that into a bar and a separate background frame. Cancelling only the bar left an empty XP frame
        // floating on an otherwise-blank screen for the whole possession -- reported in game as "all gui
        // disappears except the experience bar".
        if (ACHudHandler.hideWhilePossessing() && (event.getName().equals(VanillaGuiLayers.CROSSHAIR)
                || event.getName().equals(VanillaGuiLayers.CONTEXTUAL_INFO_BAR)
                || event.getName().equals(VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND)
                || event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME))) {
            event.setCanceled(true);
        }
        if (ACHudHandler.hideExperienceLevel() && event.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onNukeFlashOverlay(RenderGuiEvent.Post event) {
        // AC's two fullscreen overlays, in 1.21.1's order: flash first, possession mask on top.
        ACHudHandler.drawNukeFlash(event.getGuiGraphics(), event.getPartialTick());
        ACHudHandler.drawWatcherPossession(event.getGuiGraphics(), event.getPartialTick());
    }

    @SubscribeEvent
    public void onPostRenderGuiOverlay(RenderGuiLayerEvent.Post event) {
        if (event.getName().equals(VanillaGuiLayers.HOTBAR)) {
            ACHudHandler.drawMountAndArmorMeters(event.getGuiGraphics());
        }
        if (event.getName().equals(VanillaGuiLayers.PLAYER_HEALTH)) {
            ACHudHandler.drawIrradiatedHearts(event.getGuiGraphics());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void renderBossOverlay(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (ACHudHandler.isAcBossBar(event.getBossEvent().getId())) {
            event.setCanceled(true);
            ACHudHandler.drawAcBossBar(event.getGuiGraphics(), event.getX(), event.getY(), event.getBossEvent());
            event.setIncrement(event.getIncrement() + ACHudHandler.AC_BOSS_BAR_INCREMENT_DELTA);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void fogRender(ViewportEvent.RenderFog event) {
        com.github.alexmodguy.alexscaves.client.fog.ACFogHandler.modifyFogPlanes(event.getCamera(),
                (float) event.getPartialTick(), event.getFogData());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void fogColor(ViewportEvent.ComputeFogColor event) {
        Vector4f color = new Vector4f(event.getRed(), event.getGreen(), event.getBlue(), 1.0F);
        com.github.alexmodguy.alexscaves.client.fog.ACFogHandler.modifyFogColor(event.getCamera(),
                (float) event.getPartialTick(), color);
        event.setRed(color.x);
        event.setGreen(color.y);
        event.setBlue(color.z);
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        ACClientTickHandler.onClientTick();
    }

    @SubscribeEvent
    public void onRenderBlockScreenEffect(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER
                && ACClientEventHooks.shouldCancelWaterScreenEffect(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onComputeFOV(ViewportEvent.ComputeFov event) {
        if (event.getCamera().entity() instanceof PossessesCamera) {
            event.setFOV(90);
        }
        Player player = Minecraft.getInstance().player;
        FogType fogtype = event.getCamera().getFluidInCamera();
        if (player != null && player.isPassenger() && player.getVehicle() instanceof SubmarineEntity
                && fogtype == FogType.WATER) {
            float f = (float) Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get(), 1.0D, 0.85714287F);
            event.setFOV(event.getFOV() / f);
        }
    }

    @SubscribeEvent
    public void onComputeFOVModifier(ComputeFovModifierEvent event) {
        ItemStack itemstack = event.getPlayer().getUseItem();
        if (event.getPlayer().isUsingItem()) {
            if (itemstack.is(ACItemRegistry.DREADBOW.get())) {
                int i = event.getPlayer().getTicksUsingItem();
                float f1 = (float) i / 20.0F;
                if (f1 > 1.0F) {
                    f1 = 1.0F;
                } else {
                    f1 *= f1;
                }
                event.setNewFovModifier(event.getFovModifier() * (1.0F - f1 * 0.15F));
            }
        }
    }

    // A finished cave map is drawn like a vanilla filled map - held up in front of the player, one- or two-handed.
    // That choice depends on the ItemDisplayContext, which a minecraft:special model renderer never receives, so it
    // has to be driven from the hand renderer. Cancelling replaces the normal item-in-hand draw entirely.
    @SubscribeEvent
    public void renderCaveMapInHand(RenderHandEvent event) {
        if (com.github.alexmodguy.alexscaves.client.render.misc.CaveMapRenderHelper.shouldRenderAsCaveMap(event.getItemStack())) {
            com.github.alexmodguy.alexscaves.client.render.misc.CaveMapRenderHelper.renderFirstPersonCaveMap(
                    event.getPoseStack(), event.getSubmitNodeCollector(), event.getPackedLight(), event.getHand(),
                    event.getItemStack(), event.getPartialTick(), event.getEquipProgress(), event.getSwingProgress());
            event.setCanceled(true);
        }
    }

}
