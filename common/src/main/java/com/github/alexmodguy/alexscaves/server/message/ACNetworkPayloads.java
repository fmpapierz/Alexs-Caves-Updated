package com.github.alexmodguy.alexscaves.server.message;

import com.github.alexmodguy.alexscaves.platform.services.IPayloadRegistrar;

/**
 * The single, loader-agnostic list of Alex's Caves' network payloads. Each loader builds an
 * {@link IPayloadRegistrar} and calls {@link #register} at the appropriate point in its lifecycle
 * (NeoForge: {@code RegisterPayloadHandlersEvent}; Fabric: mod init).
 *
 * <p>Both loaders drive this one list, so a payload added here is picked up by both registrars with no
 * per-loader edit. Handlers reach the client through {@link com.github.alexmodguy.alexscaves.AlexsCaves#PROXY}
 * rather than client classes directly, so this package stays loadable on a dedicated server.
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
        registrar.clientbound(ACAnimationMessage.TYPE, ACAnimationMessage.CODEC, ACAnimationMessage::handle);
        registrar.clientbound(SyncTickRateMessage.TYPE, SyncTickRateMessage.CODEC, SyncTickRateMessage::handle);
        registrar.clientbound(BookRecipeMessage.TYPE, BookRecipeMessage.CODEC, BookRecipeMessage::handle);

        // Bidirectional
        registrar.bidirectional(UpdateItemTagMessage.TYPE, UpdateItemTagMessage.CODEC, UpdateItemTagMessage::handle);
        // CaveBookProgress pushes the player's cave-book tag in both directions (replaces Citadel's PropertiesMessage).
        registrar.bidirectional(ACCitadelTagMessage.TYPE, ACCitadelTagMessage.CODEC, ACCitadelTagMessage::handle);

        // Client -> server
        registrar.serverbound(MultipartEntityMessage.TYPE, MultipartEntityMessage.CODEC, MultipartEntityMessage::handle);
        registrar.serverbound(SpelunkeryTableChangeMessage.TYPE, SpelunkeryTableChangeMessage.CODEC, SpelunkeryTableChangeMessage::handle);
        registrar.serverbound(PlayerJumpFromMagnetMessage.TYPE, PlayerJumpFromMagnetMessage.CODEC, PlayerJumpFromMagnetMessage::handle);
        registrar.serverbound(MountedEntityKeyMessage.TYPE, MountedEntityKeyMessage.CODEC, MountedEntityKeyMessage::handle);
        registrar.serverbound(PossessionKeyMessage.TYPE, PossessionKeyMessage.CODEC, PossessionKeyMessage::handle);
        registrar.serverbound(BeholderRotateMessage.TYPE, BeholderRotateMessage.CODEC, BeholderRotateMessage::handle);
        registrar.serverbound(ArmorKeyMessage.TYPE, ArmorKeyMessage.CODEC, ArmorKeyMessage::handle);
        registrar.serverbound(DanceToJukeboxMessage.TYPE, DanceToJukeboxMessage.CODEC, DanceToJukeboxMessage::handle);
        registrar.serverbound(RequestBookRecipeMessage.TYPE, RequestBookRecipeMessage.CODEC, RequestBookRecipeMessage::handle);
    }
}
