package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.server.block.blockentity.HologramProjectorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HologramProjectorBlockRenderer<T extends HologramProjectorBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final Map<BlockPos, HologramProjectorBlockEntity> allOnScreen = new HashMap<>();
    private static final Map<UUID, PlayerInfo> playerInfo = new HashMap<>();

    private static PlayerModel playerModel = null;
    private static PlayerModel slimPlayerModel = null;

    public HologramProjectorBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    // Called from ClientEvents on the level-render hook. Signature kept stable for that caller.
    public static void renderEntireBatch(LevelRenderer levelRenderer, PoseStack poseStack, int renderTick, Camera camera, float partialTick) {
        // TODO(26.2-render): port the hologram batch to the submit pipeline. The old path obtained a
        // MultiBufferSource.BufferSource (removed in 26.2), pushed a HOLOGRAM post effect via
        // PostEffectRegistry.renderEffectForNextTick(ClientProxy.HOLOGRAM_SHADER), drew the projector light pad +
        // cone (ACRenderTypes.getHologramLights) and the held entity/player model (ACRenderTypes.getHologram).
        // Reimplement via SubmitNodeCollector + the reauthored hologram RenderPipeline. For now just drain the queue.
        allOnScreen.clear();
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // This renderer batches: the actual draw happens in renderEntireBatch from a level-render hook.
        // TODO(26.2-render): registration into allOnScreen needs the live BlockEntity (not the render state).
        // Move enqueue into extractRenderState (which still receives the BlockEntity) or a custom render state.
    }

    private static PlayerInfo getPlayerInfo(UUID uuid) {
        if (!playerInfo.containsKey(uuid)) {
            playerInfo.put(uuid, Minecraft.getInstance().getConnection().getPlayerInfo(uuid));
        }
        return playerInfo.get(uuid);
    }

    // TODO(26.2-render): PlayerSkin record changed in 26.2 (model() is now PlayerModelType, texture() ->
    // body().texturePath()). These helpers feed the stubbed hologram batch; updated to the new API.
    private static String getPlayerModelName(PlayerInfo playerInfo, UUID uuid) {
        return playerInfo == null ? DefaultPlayerSkin.get(uuid).model().getSerializedName() : playerInfo.getSkin().model().getSerializedName();
    }

    private static PlayerModelType getPlayerSkinModel(PlayerInfo playerInfo, UUID uuid) {
        return playerInfo == null ? DefaultPlayerSkin.get(uuid).model() : playerInfo.getSkin().model();
    }

    private static Identifier getPlayerSkinTextureLocation(PlayerInfo playerInfo, UUID uuid) {
        return playerInfo == null ? DefaultPlayerSkin.get(uuid).body().texturePath() : playerInfo.getSkin().body().texturePath();
    }

    public int getViewDistance() {
        return 128;
    }
}
