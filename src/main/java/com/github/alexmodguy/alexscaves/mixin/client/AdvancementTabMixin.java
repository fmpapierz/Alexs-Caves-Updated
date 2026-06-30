package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.client.gui.ACAdvancementTabs;
import net.minecraft.advancements.AdvancementHolder;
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

import java.util.Map;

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

    // In 1.21, the map key type changed from Advancement to AdvancementHolder
    @Shadow
    @Final
    private Map<AdvancementHolder, AdvancementWidget> widgets;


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
            // TODO(26.2-render): ACAdvancementTabs.renderTabBackground must be migrated to take GuiGraphicsExtractor (cross-cutting)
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
        // TODO(26.2-render): mouseX/mouseY are no longer passed into extractTooltips (GuiGraphicsExtractor.mouseX/mouseY are private).
        // Hover-type detection below is disabled until the new mouse-coordinate source is wired up.
        int mouseX = 0;
        int mouseY = 0;
        if (ACAdvancementTabs.isAlexsCavesWidget(((AdvancementWidgetAccessor)root).getAdvancementNode().holder())) {
            int i = Mth.floor(this.scrollX);
            int j = Mth.floor(this.scrollY);
            ACAdvancementTabs.Type hoverType = null;
            if (mouseX > 0 && mouseX < 234 && mouseY > 0 && mouseY < 113) {
                for (AdvancementWidget advancementwidget : this.widgets.values()) {
                    if (advancementwidget.isMouseOver(i, j, mouseX, mouseY)) {
                        if (ACAdvancementTabs.Type.isTreeNodeUnlocked(advancementwidget)) {
                            hoverType = ACAdvancementTabs.Type.forAdvancementHolder(((AdvancementWidgetAccessor)advancementwidget).getAdvancementNode().holder());
                        }
                    }
                }
            }
            if (hoverType != null) {
                ACAdvancementTabs.setHoverType(hoverType);
            }
        }
    }
}
