package com.github.alexmodguy.alexscaves.client.render.item.tooltip;

import com.github.alexmodguy.alexscaves.server.item.tooltip.SackOfSatingTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class ClientSackOfSatingTooltip implements ClientTooltipComponent {

    private static final Identifier FOOD_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/food_empty");
    private static final Identifier FOOD_HALF_SPRITE = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FOOD_FULL_SPRITE = Identifier.withDefaultNamespace("hud/food_full");
    private final SackOfSatingTooltip tooltipComponent;

    public ClientSackOfSatingTooltip(SackOfSatingTooltip tooltipComponent) {
        this.tooltipComponent = tooltipComponent;
    }

    @Override
    public int getHeight(Font font) {
        return tooltipComponent.getHungerValue() == 0 ? 0 : 11;
    }

    @Override
    public int getWidth(Font font) {
        return isTruncated() ? font.width(getHungerValueMultiplierText()) + 9 : Mth.ceil(tooltipComponent.getHungerValue() / 2.0D) * 9;
    }

    @Override
    public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor graphics) {
        int hungerValue = tooltipComponent.getHungerValue();
        int shanks = (int) Math.ceil(hungerValue / 2.0D);
        if (isTruncated()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY_SPRITE, x, y, 9, 9);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_FULL_SPRITE, x, y, 9, 9);
            //26.2 dropped Font's implicit alpha fixup, so a bare rgb colour draws fully transparent
            graphics.text(font, getHungerValueMultiplierText(), x + 10, y + 1, ARGB.opaque(0XA8A8A8), true);
        } else {
            for (int i = 0; i < shanks; i++) {
                boolean halfShank = i == 0 && hungerValue % 2 == 1;
                //background outline
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY_SPRITE, x + i * 9, y, 9, 9);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, halfShank ? FOOD_HALF_SPRITE : FOOD_FULL_SPRITE, x + i * 9, y, 9, 9);
            }
        }
    }

    private boolean isTruncated() {
        return tooltipComponent.getHungerValue() >= 30;
    }

    private String getHungerValueMultiplierText(){
        int hungerValue = tooltipComponent.getHungerValue();
        double d = (hungerValue / 2.0D);
        String drawText = "x";
        if(d % 1.0D == 0.0D){
            drawText += (int)d;
        }else{
            drawText += d;
        }
        return drawText;
    }
}
