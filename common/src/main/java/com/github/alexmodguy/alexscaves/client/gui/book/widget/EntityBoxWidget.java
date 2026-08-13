package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class EntityBoxWidget extends EntityWidget {

    @Expose
    @SerializedName("box_width")
    private float boxWidth;
    @Expose
    @SerializedName("box_height")
    private float boxHeight;
    @Expose
    @SerializedName("box_scale")
    private float boxScale;
    @Expose
    @SerializedName("entity_x_offset")
    private float entityXOffset;
    @Expose
    @SerializedName("entity_y_offset")
    private float entityYOffset;
    @Expose
    @SerializedName("box_image")
    private String borderImage;

    @Expose(serialize = false, deserialize = false)
    private Identifier borderTexture;

    private static final int BORDER_TEXTURE_SIZE = 64;
    private static final int PIX_WIDTH_CORNER = 10;
    private static final int PIX_WIDTH_LINE = 4;

    public EntityBoxWidget(int displayPage, String entityId, boolean sepia, float boxWidth, float boxHeight, float boxScale, float entityXOffset, float entityYOffset, String borderImage, String entityNBT, int x, int y, float scale) {
        super(displayPage, Type.ENTITY_BOX, entityId, sepia, entityNBT, x, y, scale);
        this.boxHeight = boxHeight;
        this.boxWidth = boxWidth;
        this.borderImage = borderImage;
        this.boxScale = boxScale;
        this.entityXOffset = entityXOffset;
        this.entityYOffset = entityYOffset;
    }

    /**
     * The eight-piece border (four corners, four edges) framing the entity. Geometry, UVs and pose order are the
     * 1.21.1 ones untouched; only the plumbing changed — {@code MultiBufferSource.getBuffer} became
     * {@link SubmitNodeCollector#submitCustomGeometry}, which snapshots the pose at submit time, so each piece
     * still lands at the transform it was submitted under.
     *
     * <p>NOTE(26.2-render): the original bracketed this with {@code Lighting.setupForFlatItems()}. There is no
     * per-draw equivalent in 26.2: {@code Lighting#setupFor} writes one global uniform that applies to whatever
     * is being flushed, and every submit made here is deferred to the end of the picture-in-picture pass, which
     * {@code ACBookRenderer} opens with {@code Lighting.Entry.ENTITY_IN_UI} for the whole book. It does not
     * matter for any border AC ships: those are all {@code sepia}, and {@code ACInternalShaders.SEPIA} is unlit
     * by design — its {@code core/unlit_tint} vertex stage samples neither the lightmap nor the diffuse lights —
     * so the quads draw at full brightness either way. A non-sepia border falls to
     * {@code RenderTypes.entityTranslucent}, which is lit, and would come out dimmer than it did pre-26.2;
     * fixing that means splitting the book's PiP pass by lighting entry, which belongs in ACBookRenderer, not
     * here.</p>
     */
    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (this.borderTexture == null) {
            this.borderTexture = Identifier.parse(borderImage);
        }
        poseStack.pushPose();
        poseStack.translate(this.entityXOffset * getScale(), this.entityYOffset * getScale(), 0);
        super.render(poseStack, submitNodeCollector, partialTicks, onFlippingPage);
        poseStack.popPose();
        RenderType renderType = ACRenderTypes.getBookWidget(this.borderTexture, this.isSepia());

        float endUV = PIX_WIDTH_CORNER + PIX_WIDTH_LINE;
        float endSub = PIX_WIDTH_CORNER / 2F;
        float endUV1 = endUV + PIX_WIDTH_CORNER;

        poseStack.pushPose();
        poseStack.translate(0, 0, 2);
        poseStack.translate(getX() - boxWidth * 0.5F * boxScale, getY() - boxHeight * 0.5F * boxScale, -15);
        poseStack.scale(boxScale, boxScale, 1F);
        poseStack.pushPose();

        poseStack.pushPose();
        poseStack.translate(0, 0, 2);
        renderCorner(poseStack, submitNodeCollector, renderType, 0, PIX_WIDTH_CORNER, 0, PIX_WIDTH_CORNER);
        poseStack.popPose();

        renderQuad(poseStack, submitNodeCollector, renderType, boxWidth - endSub, PIX_WIDTH_CORNER / 2F, -PIX_WIDTH_CORNER / 2F, PIX_WIDTH_CORNER / 2F, PIX_WIDTH_CORNER, PIX_WIDTH_CORNER + PIX_WIDTH_LINE, 0, PIX_WIDTH_CORNER);

        poseStack.pushPose();
        poseStack.translate(boxWidth, 0, 2);
        renderCorner(poseStack, submitNodeCollector, renderType, endUV, endUV1, 0, PIX_WIDTH_CORNER);
        poseStack.popPose();

        renderQuad(poseStack, submitNodeCollector, renderType, PIX_WIDTH_CORNER / 2F, -PIX_WIDTH_CORNER / 2F, PIX_WIDTH_CORNER / 2F - 0.1F, boxHeight - endSub, 0, PIX_WIDTH_CORNER, PIX_WIDTH_CORNER, PIX_WIDTH_CORNER + PIX_WIDTH_LINE);

        poseStack.pushPose();
        poseStack.translate(0, boxHeight, 2);
        renderCorner(poseStack, submitNodeCollector, renderType, 0, PIX_WIDTH_CORNER, endUV, endUV1);
        poseStack.popPose();

        renderQuad(poseStack, submitNodeCollector, renderType, boxWidth - endSub, PIX_WIDTH_CORNER / 2F, boxHeight - PIX_WIDTH_CORNER / 2F, boxHeight + PIX_WIDTH_CORNER / 2F, PIX_WIDTH_CORNER, PIX_WIDTH_CORNER + PIX_WIDTH_LINE, PIX_WIDTH_LINE + PIX_WIDTH_CORNER, PIX_WIDTH_LINE + PIX_WIDTH_CORNER * 2);

        poseStack.pushPose();
        poseStack.translate(boxWidth, boxHeight, 2);
        renderCorner(poseStack, submitNodeCollector, renderType, endUV, endUV1, endUV, endUV1);
        poseStack.popPose();

        renderQuad(poseStack, submitNodeCollector, renderType, boxWidth + PIX_WIDTH_CORNER / 2F, boxWidth - PIX_WIDTH_CORNER / 2F, PIX_WIDTH_CORNER / 2F - 0.1F, boxHeight - endSub, PIX_WIDTH_LINE + PIX_WIDTH_CORNER, PIX_WIDTH_LINE + PIX_WIDTH_CORNER * 2, PIX_WIDTH_CORNER, PIX_WIDTH_CORNER + PIX_WIDTH_LINE);

        poseStack.popPose();
        poseStack.popPose();
    }

    private void renderCorner(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, RenderType renderType, float u0, float u1, float v0, float v1) {
        float texWidth = (u1 - u0) / 2F;
        float texHeight = (v1 - v0) / 2F;
        renderQuad(poseStack, submitNodeCollector, renderType, texWidth, -texWidth, -texHeight, texHeight, u0, u1, v0, v1);
    }

    /**
     * One border quad. {@code ACRenderTypes.getBookWidget} is an entity-format type either way it resolves, so
     * every vertex carries uv/overlay/light/normal; the 1.21.1 code's unused {@code Pose#normal()} lookup is
     * gone. The pose is read inside the lambda because {@code submitCustomGeometry} defers the draw — it hands
     * back the copy it took of {@code poseStack.last()} at submit time, which is exactly the transform this
     * piece was positioned at.
     */
    private void renderQuad(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, RenderType renderType, float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1) {
        float scaledU0 = u0 / (float) BORDER_TEXTURE_SIZE;
        float scaledU1 = u1 / (float) BORDER_TEXTURE_SIZE;
        float scaledV0 = v0 / (float) BORDER_TEXTURE_SIZE;
        float scaledV1 = v1 / (float) BORDER_TEXTURE_SIZE;

        submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            vertexConsumer.addVertex(matrix4f, x0, y0, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU1, scaledV0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, x1, y0, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU0, scaledV0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, x1, y1, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU0, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, x0, y1, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(scaledU1, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
        });
    }
}
