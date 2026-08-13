package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.misc.CaveMapRenderer;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.CaveMapItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws a filled cave map inside an item frame instead of the flat item model.
 *
 * <p>26.2 split {@code render(ItemFrame, float, float, PoseStack, MultiBufferSource, int)} into
 * {@code extractRenderState} + {@code submit(ItemFrameRenderState, …)}, and {@code ItemFrameRenderState} carries
 * only an {@code ItemStackRenderState} and a vanilla {@code MapId} — never the raw stack — so the cave-map test
 * runs off the source entity stored on every render state by {@code EntityRendererExtractMixin}.</p>
 */
@Mixin(ItemFrameRenderer.class)
public abstract class ItemFrameRendererMixin {

    @Shadow
    @Final
    private BlockModelResolver blockModelResolver;

    @Shadow
    public abstract Vec3 getRenderOffset(ItemFrameRenderState state);

    /**
     * Vanilla only resolves the {@code map=true} item-frame block model when the framed stack is a vanilla filled
     * map ({@code state.mapId != null}); a cave map is not one, so it would otherwise get the {@code map=false}
     * frame with its backing plate showing through. 1.21.1 hard-coded MAP_FRAME_LOCATION/GLOW_MAP_FRAME_LOCATION
     * for exactly this reason.
     */
    @Inject(
            method = {"Lnet/minecraft/client/renderer/entity/ItemFrameRenderer;extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V"},
            remap = true,
            at = @At(value = "TAIL")
    )
    private void ac_extractCaveMapFrameModel(ItemFrame entity, ItemFrameRenderState state, float partialTicks, CallbackInfo ci) {
        if (!state.isInvisible && ac_isFilledCaveMap(entity.getItem())) {
            this.blockModelResolver.updateForItemFrame(state.frameModel, state.isGlowFrame, true);
        }
    }

    /**
     * Injected after vanilla's own {@code super.submit(...)} rather than at HEAD so the leash/name-tag pass that
     * 1.21.1 replicated by hand (via the NeoForge RenderNameTagEvent, which :common cannot use) still runs; only
     * the frame + item draw below it is replaced.
     */
    @Inject(
            method = {"Lnet/minecraft/client/renderer/entity/ItemFrameRenderer;submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"},
            remap = true,
            cancellable = true,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void ac_renderArmWithItem(ItemFrameRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, CallbackInfo ci) {
        ItemFrame entity = ACEntityRenderHelper.source(state, ItemFrame.class);
        if (entity == null) {
            return;
        }
        ItemStack itemstack = entity.getItem();
        if (!ac_isFilledCaveMap(itemstack)) {
            return;
        }
        ci.cancel();
        poseStack.pushPose();
        Direction direction = state.direction;
        Vec3 vec3 = this.getRenderOffset(state);
        poseStack.translate(-vec3.x(), -vec3.y(), -vec3.z());
        poseStack.translate((double) direction.getStepX() * 0.46875D, (double) direction.getStepY() * 0.46875D, (double) direction.getStepZ() * 0.46875D);
        // 1.21.1 read entity.getXRot()/180 - entity.getYRot(); those are derived from the facing in
        // HangingEntity#setDirection, and 26.2 derives them from the Direction on the render state instead. Same
        // angles, but taken from the state so this stays inside the submit phase.
        float xRot;
        float yRot;
        if (direction.getAxis().isHorizontal()) {
            xRot = 0.0F;
            yRot = 180.0F - direction.toYRot();
        } else {
            xRot = (float) (-90 * direction.getAxisDirection().getStep());
            yRot = 180.0F;
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(xRot));
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        if (!state.frameModel.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            state.frameModel.submitWithZOffset(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
        int j = state.rotation % 4 * 2;
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) j * 360.0F / 8.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        float scale = 1F / 128F;
        poseStack.scale(scale, scale, scale);
        // fullFrame=true makes CaveMapRenderer apply its own translate(-64, -64, 55), i.e. the centring and the
        // z lift off the frame face that vanilla's own map branch does with translate(-64, -64, 0)/(0, 0, -1).
        CaveMapRenderer.getMapFor(itemstack, false).render(poseStack, submitNodeCollector, itemstack, true, state.lightCoords);
        poseStack.popPose();
    }

    @Unique
    private static boolean ac_isFilledCaveMap(ItemStack stack) {
        return stack.is(ACItemRegistry.CAVE_MAP.get()) && CaveMapItem.isFilled(stack);
    }
}
