package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class SpelunkeryTableDrawable implements IDrawable {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/spelunkery_table_jei.png");
    private static final Identifier TEXTURE_WIDGETS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/spelunkery_table_widgets.png");

    @Override
    public int getWidth() {
        return 136;
    }

    @Override
    public int getHeight() {
        return 27;
    }

    // 26.2: GuiGraphics -> GuiGraphicsExtractor; blit now takes (RenderPipeline, Identifier, x, y, u, v, w, h, texW, texH)
    @Override
    public void draw(GuiGraphicsExtractor guiGraphics, int xOffset, int yOffset) {
        int i = xOffset;
        int j = yOffset;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i, j, 0, 0, getWidth(), getHeight(), 256, 256);
        // Null-guarded for the same reason as NuclearFurnaceDrawable: draw() only regained a call site now that
        // the category draws its own panel, and a disconnect clears Minecraft#player before the open recipe
        // screen is swapped out.
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        int bulbs = localPlayer == null ? 0 : localPlayer.tickCount % 40 / 10;
        for (int bulb = 0; bulb < bulbs; bulb++) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE_WIDGETS, i + 56 + bulb * 15, j + 7, 0, 0, 13, 14, 256, 256);
        }
    }
}
