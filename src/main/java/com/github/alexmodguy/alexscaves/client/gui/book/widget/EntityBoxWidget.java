package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;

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

    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (this.borderTexture == null) {
            this.borderTexture = Identifier.parse(borderImage);
        }
        poseStack.pushPose();
        poseStack.translate(this.entityXOffset * getScale(), this.entityYOffset * getScale(), 0);
        super.render(poseStack, submitNodeCollector, partialTicks, onFlippingPage);
        poseStack.popPose();
        // TODO(26.2-render): MultiBufferSource/VertexConsumer quad path removed; Lighting.setupForFlatItems gone.
        // Reimplement the 8-piece (4 corners + 4 edges) textured border via SubmitNodeCollector using
        // ACRenderTypes.getBookWidget(borderTexture, isSepia()). Original geometry preserved in git: a box of
        // boxWidth x boxHeight at (getX,getY) scaled by boxScale, with PIX_WIDTH_CORNER=10 / PIX_WIDTH_LINE=4 atlas
        // regions on a 64px texture (see renderCorner/renderQuad below). All draw helpers removed for COMPILE-FIRST.
    }
}
