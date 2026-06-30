package com.github.alexmodguy.alexscaves.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFrameRenderer.class)
public abstract class ItemFrameRendererMixin {

    // 26.2: ItemFrameRenderer was rewritten to the render-state pipeline. The old
    //   render(ItemFrame, float, float, PoseStack, MultiBufferSource, int)V
    // entrypoint became
    //   submit(ItemFrameRenderState, PoseStack, SubmitNodeCollector, CameraRenderState)V.
    // The following symbols used by the original mixin were REMOVED/relocated in 26.2:
    //   - ModelResourceLocation.vanilla(...) (class moved under client.resources.model; the
    //     item_frame map model is now resolved internally via the BlockModelRenderState on the state)
    //   - Sheets.solidBlockSheet() / blockRenderer (BlockRenderDispatcher) field -> BlockModelResolver
    //   - MultiBufferSource / renderNameTag(ItemFrame, Component, PoseStack, MultiBufferSource, int, float)
    //   - getRenderOffset(ItemFrame, float) -> getRenderOffset(ItemFrameRenderState)
    //   - shouldShowName(ItemFrame) -> shouldShowName(T, double distanceToCameraSq)
    //   - RenderNameTagEvent constructor signature changed and the type is abstract now
    //   - ItemFrame#getItem()/getDirection()/getXRot()/getYRot()/getRotation() now live on the state
    @Inject(
            method = {"Lnet/minecraft/client/renderer/entity/ItemFrameRenderer;submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    private void ac_renderArmWithItem(ItemFrameRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, CallbackInfo ci) {
        // TODO(26.2-render): re-implement the filled-cave-map item-frame override against the
        // render-state + SubmitNodeCollector pipeline. Detection previously used
        // entity.getItem().is(ACItemRegistry.CAVE_MAP) && CaveMapItem.isFilled(stack); the raw
        // ItemStack is no longer carried on ItemFrameRenderState (only ItemStackRenderState + mapId),
        // so the cave-map flag must be extracted in ItemFrameRenderer#extractRenderState (separate
        // mixin/AT) and stashed on the render state. The original 1.21 body is preserved below.
        //
        // ItemStack itemstack = entity.getItem();
        // if (itemstack.is(ACItemRegistry.CAVE_MAP.get()) && CaveMapItem.isFilled(itemstack)) {
        //     ci.cancel();
        //     var ev = new RenderNameTagEvent(entity, entity.getDisplayName(), self, poseStack, bufferSource, packedLight, partialTicks);
        //     NeoForge.EVENT_BUS.post(ev);
        //     if (ev.canRender().isTrue() || (ev.canRender().isDefault() && shouldShowName(entity))) {
        //         renderNameTag(entity, ev.getContent(), poseStack, bufferSource, packedLight, partialTicks);
        //     }
        //     poseStack.pushPose();
        //     Direction direction = entity.getDirection();
        //     Vec3 vec3 = getRenderOffset(entity, partialTicks);
        //     poseStack.translate(-vec3.x(), -vec3.y(), -vec3.z());
        //     poseStack.translate(direction.getStepX()*0.46875, direction.getStepY()*0.46875, direction.getStepZ()*0.46875);
        //     poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        //     poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
        //     if (!entity.isInvisible()) { /* render item_frame map model via BlockModelResolver */ }
        //     int j = entity.getRotation() % 4 * 2;
        //     poseStack.mulPose(Axis.ZP.rotationDegrees((float) j * 360.0F / 8.0F));
        //     poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        //     float scale = 1F / 128F;
        //     poseStack.scale(scale, scale, scale);
        //     CaveMapRenderer.getMapFor(itemstack, false).render(poseStack, <SubmitNodeCollector>, itemstack, true, packedLight);
        //     poseStack.popPose();
        // }
    }
}
