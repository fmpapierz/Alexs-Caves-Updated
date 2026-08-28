package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.server.block.LecternBooks;
import com.github.alexmodguy.alexscaves.client.render.LecternBookColorAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.client.renderer.blockentity.state.LecternRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws Alex's Caves' own books in their cover colours when they rest on a lectern, the way Citadel's lectern
 * renderer did. Vanilla submits one pass of the book model with the enchanting-table book texture; a registered
 * AC book is drawn instead as two cutout passes over the same geometry — pages first, then binding — each tinted
 * from {@link LecternBooks}. Any other book is left entirely to vanilla.
 */
@Mixin(LecternRenderer.class)
public class LecternRendererMixin {

    @Unique
    private static final Identifier AC_BOOK_PAGE_TEXTURE =
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/lectern_book_pages.png");
    @Unique
    private static final Identifier AC_BOOK_BINDING_TEXTURE =
            Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/lectern_book_binding.png");
    /** Vanilla's static open-book pose, copied so the tinted passes sit exactly where the vanilla pass would. */
    @Unique
    private static final BookModel.State AC_BOOK_STATE = BookModel.State.forAnimation(0.0F, 0.1F, 0.9F, 1.2F);

    @Shadow
    @Final
    private BookModel bookModel;

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/LecternRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
            at = @At("TAIL"),
            require = 1
    )
    private void ac_extractBookColors(LecternBlockEntity blockEntity, LecternRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, CallbackInfo ci) {
        LecternBookColorAccessor colors = (LecternBookColorAccessor) state;
        if (LecternBooks.isLecternBook(blockEntity.getBook())) {
            LecternBooks.BookData data = LecternBooks.get(blockEntity.getBook());
            colors.acSetCustomBookColors(true, data.getBindingColor(), data.getPageColor());
        } else {
            colors.acSetCustomBookColors(false, 0, 0);
        }
    }

    @Inject(
            method = "submit(Lnet/minecraft/client/renderer/blockentity/state/LecternRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private void ac_submitColoredBook(LecternRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, CallbackInfo ci) {
        if (!state.hasBook || !((LecternBookColorAccessor) state).acHasCustomBookColors()) {
            return;
        }
        ci.cancel();
        LecternBookColorAccessor colors = (LecternBookColorAccessor) state;
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.0625F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yRot));
        poseStack.mulPose(Axis.ZP.rotationDegrees(67.5F));
        poseStack.translate(0.0F, -0.125F, 0.0F);
        ac_submitBookLayer(state, poseStack, submitNodeCollector, AC_BOOK_PAGE_TEXTURE, colors.acGetBookPageColor());
        ac_submitBookLayer(state, poseStack, submitNodeCollector, AC_BOOK_BINDING_TEXTURE, colors.acGetBookBindingColor());
        poseStack.popPose();
    }

    @Unique
    private void ac_submitBookLayer(LecternRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, Identifier texture, int color) {
        submitNodeCollector.submitModel(
                this.bookModel,
                AC_BOOK_STATE,
                poseStack,
                RenderTypes.entityCutout(texture),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                ARGB.opaque(color),
                null,
                0,
                state.breakProgress
        );
    }
}
