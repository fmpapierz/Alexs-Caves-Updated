package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.client.gui.ACAdvancementTabs;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(AdvancementTab.class)
public class AdvancementTabMixin {

    @Shadow
    private boolean centered;

    @Shadow
    private double scrollX;

    @Shadow
    private double scrollY;

    @Shadow
    private int maxX;

    @Shadow
    private int minX;

    @Shadow
    private int maxY;

    @Shadow
    private int minY;

    @Shadow
    @Final
    private DisplayInfo display;

    @Shadow
    @Final
    private AdvancementWidget root;

    // 26.2: AdvancementTab#tick(relativeMouseX, relativeMouseY) now does the hover hit-test itself and caches the
    // result here. The screen feeds it the same window-relative coordinates the 1.21.1 mixin hit-tested by hand
    // (mouseX - leftPos - 9, mouseY - topPos - 18) behind the same 0..234 / 0..113 gate, so this field IS the old
    // per-widget isMouseOver loop, already computed.
    @Shadow
    @Nullable
    private AdvancementWidget hovered;


    // 26.2: AdvancementTab.drawContents(GuiGraphics,II) -> extractContents(GuiGraphicsExtractor,II)
    @Inject(
            method = {"Lnet/minecraft/client/gui/screens/advancements/AdvancementTab;extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"},
            remap = true,
            cancellable = true,
            at = @At(value = "HEAD")
    )
    private void ac_drawContents(GuiGraphicsExtractor guiGraphics, int topX, int topY, CallbackInfo ci) {
        if (ACAdvancementTabs.isAlexsCavesWidget(((AdvancementWidgetAccessor)root).getAdvancementNode().holder())) {
            ci.cancel();
            guiGraphics.enableScissor(topX, topY, topX + 234, topY + 113);
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate((float) topX, (float) topY);
            if (!this.centered) {
                this.scrollX = (double) (117 - (this.maxX + this.minX) / 2);
                this.scrollY = (double) (56 - (this.maxY + this.minY) / 2);
                this.centered = true;
            }
            int width = this.maxX - this.minX;
            int height = this.maxY - this.minY;
            int i = Mth.floor(this.scrollX);
            int j = Mth.floor(this.scrollY);
            ACAdvancementTabs.setDimensions(width, height);
            ACAdvancementTabs.renderTabBackground(guiGraphics, topX, topY, this.display, this.scrollX, this.scrollY);
            this.root.extractConnectivity(guiGraphics, i, j, true);
            this.root.extractConnectivity(guiGraphics, i, j, false);
            this.root.extractRenderState(guiGraphics, i, j);
            guiGraphics.pose().popMatrix();
            guiGraphics.disableScissor();
        }
    }

    // 26.2: AdvancementTab.drawTooltips(GuiGraphics,IIII) -> extractTooltips(GuiGraphicsExtractor,II)
    @Inject(
            method = {"Lnet/minecraft/client/gui/screens/advancements/AdvancementTab;extractTooltips(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"},
            remap = true,
            at = @At(value = "HEAD")
    )
    private void ac_drawTooltips(GuiGraphicsExtractor guiGraphics, int topX, int topY, CallbackInfo ci) {
        if (ACAdvancementTabs.isAlexsCavesWidget(((AdvancementWidgetAccessor)root).getAdvancementNode().holder())) {
            AdvancementWidget hoveredWidget = this.hovered;
            if (hoveredWidget != null && ACAdvancementTabs.Type.isTreeNodeUnlocked(hoveredWidget)) {
                ACAdvancementTabs.setHoverType(ACAdvancementTabs.Type
                        .forAdvancementHolder(((AdvancementWidgetAccessor) hoveredWidget).getAdvancementNode().holder()));
            }
        }
    }
}
