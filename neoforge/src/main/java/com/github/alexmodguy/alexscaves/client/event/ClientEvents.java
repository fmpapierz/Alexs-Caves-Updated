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
 * <p>The four render hooks that used to arrive here as Citadel events — magnetic rotation, hand posing,
 * splash text and glow outlines — now fire directly from AC's own mixins in {@code :common}
 * ({@code EntityRendererExtractMixin}, {@code LivingEntityRendererSetupRotationsMixin},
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

    // TODO(26.2-render): RenderLivingEvent in 26.2 no longer exposes the LivingEntity
    // (getEntity()), MultiBufferSource (getMultiBufferSource()) or getPackedLight(); it now
    // provides a LivingEntityRenderState (getRenderState()) and a SubmitNodeCollector
    // (getSubmitNodeCollector()). The pre/post hooks below relied on the live entity (UUID
    // blocking, magnet head rotation reset, raygun rays, darkness-incarnate trail mesh) which
    // cannot be reconstructed from the render state without capturing that data at extraction
    // time. Handlers stubbed so they compile.
    @SubscribeEvent
    public void preRenderLiving(RenderLivingEvent.Pre<?, ?, ?> event) {
        // TODO(26.2-render): port UUID-based render blocking + magnet head rotation using the
        // render state / entity capture. Original logic:
        //   if (entity instanceof HeadRotationEntityAccessor m) m.setMagnetHeadRotation();
        //   if (blockedEntityRenders.contains(entity.getUUID())) { ... event.setCanceled(true); }
    }

    @SubscribeEvent
    public void postRenderLiving(RenderLivingEvent.Post<?, ?, ?> event) {
        // TODO(26.2-render): port magnet head reset, RaygunRenderHelper.renderRaysFor, and the
        // DARKNESS_INCARNATE trail quad mesh (was drawn into MultiBufferSource via
        // RenderTypes.entityTranslucent(TRAIL_TEXTURE)). Needs SubmitNodeCollector +
        // captured entity data on the render state. Until this lands, the trail ring buffers
        // maintained by ACClientEventHooks.onEntityTickPost have no reader.
    }

    // TODO(26.2-render): the old postRenderStage(RenderLevelStageEvent) handler was removed — in 26.2
    // RenderLevelStageEvent is abstract and fires as distinct subclasses (AfterSky, AfterTranslucentBlocks,
    // ...), so you cannot @SubscribeEvent the base class (it throws at registration). Re-port the batch
    // post-effect renders (submarine/watcher/sugar-rush post FX, raygun rays, Ambersol/Hologram/Corrodent/
    // Licowitch batches) as separate handlers on the matching subclasses once those batch renderers are
    // migrated to the SubmitNodeCollector pipeline.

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
        // TODO(26.2-render): VanillaGuiLayers.EXPERIENCE_BAR -> EXPERIENCE_LEVEL, and JUMP_METER
        // was folded into the contextual info bar (CONTEXTUAL_INFO_BAR) in 26.2.
        if (ACHudHandler.hideWhilePossessing() && (event.getName().equals(VanillaGuiLayers.CROSSHAIR)
                || event.getName().equals(VanillaGuiLayers.CONTEXTUAL_INFO_BAR)
                || event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME))) {
            event.setCanceled(true);
        }
        if (ACHudHandler.hideExperienceLevel() && event.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onNukeFlashOverlay(RenderGuiEvent.Post event) {
        ACHudHandler.drawNukeFlash(event.getGuiGraphics(), event.getPartialTick());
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
