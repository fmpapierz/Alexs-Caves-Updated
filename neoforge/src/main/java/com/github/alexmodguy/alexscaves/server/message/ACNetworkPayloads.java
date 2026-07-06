package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.platform.services.IPayloadRegistrar;

/**
 * The single, loader-agnostic list of Alex's Caves' network payloads. Each loader builds an
 * {@link IPayloadRegistrar} and calls {@link #register} at the appropriate point in its lifecycle
 * (NeoForge: {@code RegisterPayloadHandlersEvent}; Fabric: mod init).
 *
 * <p>Currently lives in {@code :neoforge} because the message classes still reference the
 * NeoForge-side client proxy; it moves to {@code :common} once the proxy is abstracted (then Fabric
 * can register the same payloads).
 */
public final class ACNetworkPayloads {

    private ACNetworkPayloads() {
    }

    public static void register(IPayloadRegistrar registrar) {
        // Server -> client
        registrar.clientbound(WorldEventMessage.TYPE, WorldEventMessage.CODEC, WorldEventMessage::handle);
        registrar.clientbound(UpdateCaveBiomeMapTagMessage.TYPE, UpdateCaveBiomeMapTagMessage.CODEC, UpdateCaveBiomeMapTagMessage::handle);
        registrar.clientbound(UpdateBossEruptionStatus.TYPE, UpdateBossEruptionStatus.CODEC, UpdateBossEruptionStatus::handle);
        registrar.clientbound(UpdateBossBarMessage.TYPE, UpdateBossBarMessage.CODEC, UpdateBossBarMessage::handle);
        registrar.clientbound(UpdateEffectVisualityEntityMessage.TYPE, UpdateEffectVisualityEntityMessage.CODEC, UpdateEffectVisualityEntityMessage::handle);
        registrar.clientbound(BeholderSyncMessage.TYPE, BeholderSyncMessage.CODEC, BeholderSyncMessage::handle);
        registrar.clientbound(SundropRainbowMessage.TYPE, SundropRainbowMessage.CODEC, SundropRainbowMessage::handle);
        registrar.clientbound(SpelunkeryTableCompleteTutorialMessage.TYPE, SpelunkeryTableCompleteTutorialMessage.CODEC, SpelunkeryTableCompleteTutorialMessage::handle);
        registrar.clientbound(UpdateMagneticDataMessage.TYPE, UpdateMagneticDataMessage.CODEC, UpdateMagneticDataMessage::handle);

        // Bidirectional
        registrar.bidirectional(UpdateItemTagMessage.TYPE, UpdateItemTagMessage.CODEC, UpdateItemTagMessage::handle);
        registrar.bidirectional(ACCitadelTagMessage.TYPE, ACCitadelTagMessage.CODEC, ACCitadelTagMessage::handle);

        // Client -> server
        registrar.serverbound(MultipartEntityMessage.TYPE, MultipartEntityMessage.CODEC, MultipartEntityMessage::handle);
        registrar.serverbound(SpelunkeryTableChangeMessage.TYPE, SpelunkeryTableChangeMessage.CODEC, SpelunkeryTableChangeMessage::handle);
        registrar.serverbound(PlayerJumpFromMagnetMessage.TYPE, PlayerJumpFromMagnetMessage.CODEC, PlayerJumpFromMagnetMessage::handle);
        registrar.serverbound(MountedEntityKeyMessage.TYPE, MountedEntityKeyMessage.CODEC, MountedEntityKeyMessage::handle);
        registrar.serverbound(PossessionKeyMessage.TYPE, PossessionKeyMessage.CODEC, PossessionKeyMessage::handle);
        registrar.serverbound(BeholderRotateMessage.TYPE, BeholderRotateMessage.CODEC, BeholderRotateMessage::handle);
        registrar.serverbound(ArmorKeyMessage.TYPE, ArmorKeyMessage.CODEC, ArmorKeyMessage::handle);
    }
}
