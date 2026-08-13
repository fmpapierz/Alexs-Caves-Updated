package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

public abstract class BookWidget {

    @Expose
    @SerializedName("display_page")
    private int displayPage;
    @Expose
    private Type type;
    @Expose
    private int x;
    @Expose
    private int y;
    @Expose
    private float scale;

    public BookWidget(int displayPage, Type type, int x, int y, float scale) {
        this.displayPage = displayPage;
        this.type = type;
        this.x = x;
        this.y = y;
        this.scale = scale;
    }

    public int getDisplayPage() {
        return displayPage;
    }

    public Type getType() {
        return type;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public float getScale() {
        return scale;
    }

    /**
     * Draws this widget onto the page. The 1.21.1 signature took a {@code MultiBufferSource.BufferSource};
     * 26.2 has no buffer source in the GUI, so widgets submit into the collector of the cave book's
     * picture-in-picture pass instead (see {@code ACBookRenderer}).
     *
     * <p>The {@link PoseStack} arrives already rotated and scaled onto the curved page by
     * {@code CaveBookScreen#renderForPageType}, i.e. in page-local units (roughly 0..135 across a page, Y down),
     * so a widget only applies its own {@code getX()}/{@code getY()}/{@code getScale()}. Every draw is deferred
     * to the end of that pass, so nothing here may rely on immediate GPU state.</p>
     */
    public abstract void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage);

    public enum Type {

        @SerializedName("image")
        IMAGE(ImageWidget.class),
        @SerializedName("item")
        ITEM(ItemWidget.class),
        @SerializedName("entity")
        ENTITY(EntityWidget.class),
        @SerializedName("entity_box")
        ENTITY_BOX(EntityBoxWidget.class),
        @SerializedName("crafting_recipe")
        CRAFTING_RECIPE(CraftingRecipeWidget.class);
        private final Class<? extends BookWidget> widgetClass;

        Type(Class<? extends BookWidget> widgetClass) {
            this.widgetClass = widgetClass;
        }

        public Class<? extends BookWidget> getWidgetClass() {
            return widgetClass;
        }

    }
}
