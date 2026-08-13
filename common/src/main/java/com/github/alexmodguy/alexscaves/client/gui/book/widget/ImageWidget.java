package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public class ImageWidget extends BookWidget {

    @Expose
    @SerializedName("image")
    private String image;
    @Expose
    private boolean sepia;
    @Expose
    private int u0;
    @Expose
    private int v0;
    @Expose
    private int u1;
    @Expose
    private int v1;
    @Expose
    private int width;
    @Expose
    private int height;

    @Expose(serialize = false, deserialize = false)
    private Identifier actualTexture;


    public ImageWidget(int displayPage, String image, boolean sepia, int u0, int v0, int u1, int v1, int width, int height, int x, int y, float scale) {
        super(displayPage, Type.IMAGE, x, y, scale);
        this.image = image;
        this.sepia = sepia;
        this.u0 = u0;
        this.v0 = v0;
        this.u1 = u1;
        this.v1 = v1;
        this.width = width;
        this.height = height;
    }


    /**
     * One textured quad on the page, in page-local units. Same four vertices, UVs, colour, packed light (240 —
     * block 15 / sky 0, exactly what the 1.21.1 code passed, not {@code LightCoordsUtil.FULL_BRIGHT}) and normal
     * as the pre-26.2 draw; only the plumbing changed, from {@code MultiBufferSource#getBuffer} to a deferred
     * {@code submitCustomGeometry}. {@link ACRenderTypes#getBookWidget} declares the ENTITY vertex format, so
     * every vertex writes colour, uv, overlay, light and normal.
     *
     * <p>The original bracketed this with {@code Lighting.setupForFlatItems()}. That has no per-widget
     * equivalent in 26.2: the collector only records the draw here and the whole picture-in-picture pass is
     * flushed later, under the single {@code Lighting.Entry} that {@code ACBookRenderer.renderToTexture} set
     * (ENTITY_IN_UI) — a {@code setupFor} call from inside a widget would leak into every other draw in the
     * pass instead of scoping to this one. It costs nothing in practice: every image widget in the book's JSON
     * is {@code sepia}, and the sepia pipeline's vertex shader (core/unlit_tint) discards lighting outright.</p>
     */
    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if(this.actualTexture == null){
            this.actualTexture = Identifier.parse(image);
        }
        float scale = getScale();
        float scaledU0 = u0 / (float)width;
        float scaledU1 = u1 / (float)width;
        float scaledV0 = v0 / (float)height;
        float scaledV1 = v1 / (float)height;
        float texWidth = (u1 - u0) / 2F;
        float texHeight = (v1 - v0) / 2F;
        float alpha = 1.0F;
        // NOTE(26.2-render): the original's Lighting.setupForFlatItems() has no per-widget equivalent — draws are
        // deferred and the whole PiP pass shares one Lighting.Entry. Harmless here; see the javadoc above.

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), -15);
        poseStack.scale(scale, scale, scale);
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getBookWidget(this.actualTexture, sepia), (pose, vertexConsumer) -> {
            Matrix4f matrix4f = pose.pose();
            vertexConsumer.addVertex(matrix4f, texWidth, -texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(scaledU1, scaledV0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, -texWidth, -texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(scaledU0, scaledV0).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, -texWidth, texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(scaledU0, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
            vertexConsumer.addVertex(matrix4f, texWidth, texHeight, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(scaledU1, scaledV1).setOverlay(NO_OVERLAY).setLight(240).setNormal(0.0F, 1.0F, 0.0F);
        });
        poseStack.popPose();
    }
}
