package com.github.alexmodguy.alexscaves.client.event;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.tick.ClientTickRateTracker;
import com.github.alexmodguy.alexscaves.client.ACWatcherPostEffect;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.fog.ACFogHandler;
import com.github.alexmodguy.alexscaves.client.gui.ACAdvancementTabs;
import com.github.alexmodguy.alexscaves.mixin.client.AdvancementTabAccessor;
import com.github.alexmodguy.alexscaves.mixin.client.AdvancementWidgetAccessor;
import com.github.alexmodguy.alexscaves.mixin.client.AdvancementsScreenAccessor;
import com.github.alexmodguy.alexscaves.server.entity.item.BeholderEyeEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.DarknessArmorItem;
import com.github.alexmodguy.alexscaves.server.item.KeybindUsingArmor;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSampler;
import com.github.alexmodguy.alexscaves.server.message.ArmorKeyMessage;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The loader-agnostic client tick. NeoForge drives this from {@code ClientTickEvent.Post}; Fabric from
 * {@code ClientTickEvents.END_CLIENT_TICK}.
 */
public final class ACClientTickHandler {

    private ACClientTickHandler() {
    }

    public static void onClientTick() {
        Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
        float partialTicks = AlexsCaves.PROXY.getPartialTicks();
        // Ages the client's copy of the tick-rate modifiers (SyncTickRateMessage installs them). The server is
        // authoritative and re-syncs when one expires there; this only keeps a client that stops hearing from the
        // server from being stuck in slow motion.
        if (!Minecraft.getInstance().isPaused() && Minecraft.getInstance().level != null
                && Minecraft.getInstance().player != null) {
            ClientTickRateTracker.getForClient(Minecraft.getInstance()).masterTick();
            tickKeybindArmor();
        }
        // Tick down bubbled effect visual timers
        ClientProxy.tickBubbledEffects();
        if (ClientProxy.shaderLoadAttemptCooldown > 0) {
            ClientProxy.shaderLoadAttemptCooldown--;
        }
        ClientProxy.prevPrimordialBossActiveAmount = ClientProxy.primordialBossActiveAmount;
        ClientProxy.prevNukeFlashAmount = ClientProxy.nukeFlashAmount;
        if (cameraEntity != null) {
            // NOTE(26.2-render): the 1.21.1 body also gaussian-sampled the surrounding biomes' sky colour
            // into ClientProxy.acSkyOverrideColor here (BiomeSampler + Biome#getSkyColor + Vec3.fromRGB24).
            // That sampling is obsolete rather than unported: Biome#getSkyColor and Vec3.fromRGB24 are both
            // gone, and per-biome sky colour is now the minecraft:visual/sky_color environment attribute,
            // which every AC cave biome JSON already declares and which vanilla blends itself through
            // Camera#attributeProbe before any AC code runs. Only the amount is still AC's to compute, and
            // it is still stored below. ClientProxy.acSkyOverrideColor consequently has no writer left; the
            // remaining AC-specific half of the old override (forcing sky brightness/darken by
            // acSkyOverrideAmount) is tracked on LevelRendererMixin and ClientLevelMixin, not here.
            ClientProxy.acSkyOverrideAmount = ACBiomeRegistry.calculateBiomeSkyOverride(cameraEntity);
            ClientProxy.lastBiomeLightColorPrev = ClientProxy.lastBiomeLightColor;
            ClientProxy.lastBiomeLightColor = calculateBiomeLightColor(cameraEntity);
            ClientProxy.lastBiomeAmbientLightAmountPrev = ClientProxy.lastBiomeAmbientLightAmount;
            ClientProxy.lastBiomeAmbientLightAmount = calculateBiomeAmbientLight(cameraEntity);
            ClientProxy.lastSampledFogNearness = ACFogHandler.calculateBiomeFogNearness(cameraEntity);
            ClientProxy.lastSampledWaterFogFarness = ACFogHandler.calculateBiomeWaterFogFarness(cameraEntity);
        }
        if (ClientProxy.renderNukeSkyDarkFor > 0) {
            ClientProxy.renderNukeSkyDarkFor--;
        }
        if (ClientProxy.muteNonNukeSoundsFor > 0) {
            ClientProxy.muteNonNukeSoundsFor--;
            if (ClientProxy.masterVolumeNukeModifier < 1.0F) {
                ClientProxy.masterVolumeNukeModifier += 0.1F;
            }
        } else if (ClientProxy.masterVolumeNukeModifier > 0.0F) {
            ClientProxy.masterVolumeNukeModifier -= 0.1F;
        }
        if (ClientProxy.lastBossLevel != Minecraft.getInstance().level) {
            ClientProxy.primordialBossActive = false;
            ClientProxy.primordialBossActiveAmount = 0;
            ClientProxy.lastBossLevel = Minecraft.getInstance().level;
        }
        if (ClientProxy.primordialBossActive) {
            if (ClientProxy.primordialBossActiveAmount < 1.0F) {
                ClientProxy.primordialBossActiveAmount += 0.025F;
            }
        } else {
            if (ClientProxy.primordialBossActiveAmount > 0.0F) {
                ClientProxy.primordialBossActiveAmount -= 0.025F;
            }
        }
        if (ClientProxy.renderNukeFlashFor > 0) {
            if (ClientProxy.nukeFlashAmount < 1F) {
                ClientProxy.nukeFlashAmount = Math.min(ClientProxy.nukeFlashAmount + 0.4F, 1F);
            }
            ClientProxy.renderNukeFlashFor--;
        } else if (ClientProxy.nukeFlashAmount > 0F) {
            ClientProxy.nukeFlashAmount = Math.max(ClientProxy.nukeFlashAmount - 0.05F, 0F);
        }
        ClientProxy.prevPossessionStrengthAmount = ClientProxy.possessionStrengthAmount;
        if (Minecraft.getInstance().getCameraEntity() instanceof PossessesCamera watcherEntity) {
            if (watcherEntity.instant()) {
                ClientProxy.possessionStrengthAmount = watcherEntity.getPossessionStrength(partialTicks);
            } else {
                if (ClientProxy.possessionStrengthAmount < watcherEntity.getPossessionStrength(partialTicks)) {
                    ClientProxy.possessionStrengthAmount = Math.min(ClientProxy.possessionStrengthAmount + 0.2F,
                            watcherEntity.getPossessionStrength(partialTicks));
                } else {
                    ClientProxy.possessionStrengthAmount = Math.max(ClientProxy.possessionStrengthAmount - 0.2F,
                            watcherEntity.getPossessionStrength(partialTicks));
                }
            }
            if (watcherEntity instanceof BeholderEyeEntity beholderEye) {
                beholderEye.setOldRots();
                beholderEye.setEyeYRot(Minecraft.getInstance().player.getYHeadRot());
                beholderEye.setEyeXRot(Minecraft.getInstance().player.getXRot());
                if (AlexsCaves.PROXY.isKeyDown(4)) {
                    AlexsCaves.PROXY.resetRenderViewEntity(Minecraft.getInstance().player);
                }
            }
        } else if (ClientProxy.possessionStrengthAmount > 0F) {
            ClientProxy.possessionStrengthAmount = Math.max(ClientProxy.possessionStrengthAmount - 0.05F, 0F);
        }
        // The full-screen post chains (watcher_perspective possession "bubble", submarine_light floodlight
        // bloom, sugar_rush saturation). Re-asserted every tick rather than installed once, because
        // Minecraft#setCameraEntity -> GameRenderer#checkEntityPostEffect clears any effect whose camera
        // entity is not a creeper/spider/enderman -- which is exactly what a possession is.
        // See ACWatcherPostEffect#tick.
        ACWatcherPostEffect.tick();
        if (Minecraft.getInstance().gui.screen() instanceof AdvancementsScreen advancementsScreen) {
            AdvancementTab selectedTab = ((AdvancementsScreenAccessor) advancementsScreen).getSelectedTab();
            if (selectedTab != null) {
                AdvancementWidget rootWidget = ((AdvancementTabAccessor) selectedTab).getRootWidget();
                if (rootWidget != null) {
                    AdvancementHolder holder = ((AdvancementWidgetAccessor) rootWidget).getAdvancementNode().holder();
                    if (ACAdvancementTabs.isAlexsCavesWidget(holder)) {
                        ACAdvancementTabs.tick();
                    }
                }
            }
        }
        if (ClientProxy.primordialBossActive && Minecraft.getInstance().level != null
                && !Minecraft.getInstance().isPaused()) {
            ClientLevel level = Minecraft.getInstance().level;
            BlockPos cameraBlockPos = Minecraft.getInstance().getCameraEntity().blockPosition();
            BlockPos.MutableBlockPos trySpawnParticleBlockPos = new BlockPos.MutableBlockPos();
            int dist = 16;
            for (int particles = 0; particles < 100; ++particles) {
                int i = cameraBlockPos.getX() + level.getRandom().nextInt(dist) - level.getRandom().nextInt(dist);
                int j = cameraBlockPos.getY() + level.getRandom().nextInt(dist) - level.getRandom().nextInt(dist);
                int k = cameraBlockPos.getZ() + level.getRandom().nextInt(dist) - level.getRandom().nextInt(dist);
                trySpawnParticleBlockPos.set(i, j, k);
                BlockState blockstate = level.getBlockState(trySpawnParticleBlockPos);
                if (!blockstate.isCollisionShapeFullBlock(level, trySpawnParticleBlockPos)) {
                    level.addParticle(ParticleTypes.ASH,
                            (double) trySpawnParticleBlockPos.getX() + level.getRandom().nextDouble(),
                            (double) trySpawnParticleBlockPos.getY() + level.getRandom().nextDouble(),
                            (double) trySpawnParticleBlockPos.getZ() + level.getRandom().nextDouble(), 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    /**
     * Polls the special-ability key for worn {@link KeybindUsingArmor} and tells the server about it.
     *
     * <p>In 1.21.1 this lived in the client half of {@code DarknessArmorItem#inventoryTick}. 26.2 made item
     * ticking server-only -- {@code ItemStack#inventoryTick} forwards to the item only
     * {@code if (level instanceof ServerLevel)} -- so the item can no longer see the client at all, and the
     * poll has to run from the client tick instead. Without it {@link ArmorKeyMessage} has no sender
     * anywhere and a fully charged cloak of darkness never activates.
     *
     * <p>Mount abilities on the same key are unaffected: those poll from the mount's own {@code tick},
     * which still runs on both sides.
     */
    private static void tickKeybindArmor() {
        if (!AlexsCaves.PROXY.isKeyDown(2)) {
            return;
        }
        Player player = AlexsCaves.PROXY.getClientSidePlayer();
        if (player == null) {
            return;
        }
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chestStack.is(ACItemRegistry.CLOAK_OF_DARKNESS.get()) && chestStack.getItem() instanceof KeybindUsingArmor armor
                && DarknessArmorItem.getMeterProgress(chestStack) >= 1.0F) {
            AlexsCaves.sendMSGToServer(new ArmorKeyMessage(EquipmentSlot.CHEST.ordinal(), player.getId(), 2));
            // Runs the same activation on the client copy so the charge meter empties on the same frame the
            // key is pressed; that is also what stops this from re-firing every tick while the key is held.
            armor.onKeyPacket(player, chestStack, 2);
        }
    }

    private static float calculateBiomeAmbientLight(Entity player) {
        int i = Minecraft.getInstance().options.biomeBlendRadius().get();
        if (i == 0) {
            return ACBiomeRegistry.getBiomeAmbientLight(player.level().getBiome(player.blockPosition()));
        } else {
            return BiomeSampler.sampleBiomesFloat(player.level(), player.position(),
                    ACBiomeRegistry::getBiomeAmbientLight);
        }
    }

    private static Vec3 calculateBiomeLightColor(Entity player) {
        int i = Minecraft.getInstance().options.biomeBlendRadius().get();
        if (i == 0) {
            return ACBiomeRegistry.getBiomeLightColorOverride(player.level().getBiome(player.blockPosition()));
        } else {
            return BiomeSampler.sampleBiomesVec3(player.level(), player.position(),
                    ACBiomeRegistry::getBiomeLightColorOverride);
        }
    }
}
