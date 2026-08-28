package com.github.alexmodguy.alexscaves.client.event;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import org.joml.Vector4f;

/**
 * NeoForge's bridge to the loader-agnostic client handlers in {@code :common}. Every body here is a
 * translator: it unpacks a NeoForge event into the shared call and packs the result back. The logic
 * lives in {@link com.github.alexmodguy.alexscaves.client.event.ACClientEventHandlers},
 * {@link ACClientEventHooks}, {@link ACClientTickHandler}, {@link ACHudHandler} and
 * {@link com.github.alexmodguy.alexscaves.client.fog.ACFogHandler}, so Fabric can drive the same code
 * from its own mixins.
 *
 * <p>The render hooks that used to arrive here as Citadel or RenderLiving events — magnetic body rotation,
 * magnet head rotation, hand posing, splash text, glow outlines, the raygun beams and the Darkness Incarnate
 * trail — now fire directly from AC's own mixins in {@code :common} ({@code EntityRendererExtractMixin},
 * {@code LivingEntityRendererSetupRotationsMixin}, {@code LivingEntityRendererExtractMixin},
 * {@code LivingEntityRendererSubmitMixin}, {@code LevelRendererFirstPersonRaysMixin},
 * {@code HumanoidModelPoseArmMixin}, {@code SplashRendererMixin}), so both loaders share one dispatch path.
 */
public class ClientEvents {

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

    // There is deliberately no RenderLivingEvent handler pair any more. The 1.21.1 one did three things, all
    // of which are now driven from :common so Fabric gets them too:
    //   * skipped the world draw of an entity AC had already drawn nested (a rider, a held mob) —
    //     EntityRenderDispatcherCameraMixin, which cancels the dispatcher's own submit and consumes the
    //     block; see ACNestedEntityRenderer#submit.
    //   * turned a magnetically attached mob's head so the model looked along the attachment face —
    //     LivingEntityRendererExtractMixin, at the tail of extractRenderState, calling
    //     ACClientEventHandlers#applyMagnetHeadRotation. It has to be at the extract rather than around the
    //     submit, because extractRenderState is what resolves yHeadRotO/yHeadRot/xRot into state.bodyRot,
    //     state.yRot and state.xRot; by submit time the model reads only the state. Note it edits the
    //     extracted state, NOT the entity's rotation fields the way the 1.21.1 pair did — Entity#setXRot
    //     clamps to [-90, 90] in 26.2 while xRotO does not, so flipping the fields desynced the two ends of
    //     the pitch interpolation and the head sheared through the gap every tick.
    //   * drew the third-person raygun beams and the Darkness Incarnate shadow trail —
    //     LivingEntityRendererSubmitMixin, injecting at the tail of LivingEntityRenderer#submit, which is the
    //     very point NeoForge posts RenderLivingEvent.Post from. The bodies live in ACWorldRenderHandler.

    // NOTE(26.2-render): the 1.21.1 postRenderStage(RenderLevelStageEvent) handler is gone and nothing it did
    // still belongs here. RenderLevelStageEvent is abstract in 26.2 and fires as distinct subclasses
    // (AfterSky, AfterOpaqueBlocks, AfterTranslucentBlocks, ...), so the base class cannot be
    // @SubscribeEvent'd — and none of the subclasses carries a SubmitNodeCollector, so they cannot draw at
    // all. Its three jobs:
    //   * The Ambersol / hologram-projector / Corrodent / Licowitch batch draws are DONE. All four moved to
    //     per-instance submits in their own renderers and renderEntireBatch was deleted with the static maps
    //     it walked; nothing is missing here.
    //   * The first-person raygun beams are DONE, in :common. LevelRendererFirstPersonRaysMixin submits them
    //     at the tail of LevelRenderer#submitFeatures, the level pass's single collection point, whose pose
    //     stack starts at the camera in world axes exactly as the old stage event's did. The pass ordering
    //     that used to come from AFTER_SKY vs AFTER_ENTITIES now comes from the two raygun render types.
    //   * The full-screen post effects are DONE and no longer live here at all. All three chains are
    //     migrated to assets/alexscaves/post_effect/ (26.2 format: watcher_perspective.json,
    //     submarine_light.json, sugar_rush.json) and driven from :common by ACWatcherPostEffect, ticked by
    //     ACClientTickHandler on both loaders with the 1.21.1 priority (submarine > watcher > sugar rush).
    //     GameRenderer#loadEffect is indeed gone, but nothing is blocked: 26.2 selects a chain by writing
    //     GameRenderer's postEffectId / effectActive, which :common reaches through the already-registered
    //     GameRendererAccessor, and the chain JSONs themselves need no registration -- ShaderManager
    //     discovers post_effect/*.json from the resource pack. The pre-26.2 leftovers under
    //     assets/alexscaves/shaders/{post,program}/ were deleted with the port, including sepia.json, which
    //     was DEAD rather than unported -- the book GUI's sepia pass became a render type,
    //     ACRenderTypes.getBookWidget(texture, sepia), so nothing could ever load that chain again.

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
