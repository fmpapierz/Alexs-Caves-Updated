package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;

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


    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if(this.actualTexture == null){
            this.actualTexture = Identifier.parse(image);
        }
        // TODO(26.2-render): MultiBufferSource/VertexConsumer.addVertex(...) quad path removed; Lighting.setupForFlatItems
        // gone. Reimplement by submitting a textured quad through SubmitNodeCollector using
        // ACRenderTypes.getBookWidget(actualTexture, sepia). Original logic preserved below:
        //   float scale = getScale();
        //   float scaledU0 = u0 / width, scaledU1 = u1 / width, scaledV0 = v0 / height, scaledV1 = v1 / height;
        //   float texWidth = (u1 - u0) / 2F, texHeight = (v1 - v0) / 2F; alpha = 1;
        //   translate(getX(), getY(), -15); scale(scale); draw quad (texWidth/texHeight) with the scaled UVs, light 240.
    }
}
