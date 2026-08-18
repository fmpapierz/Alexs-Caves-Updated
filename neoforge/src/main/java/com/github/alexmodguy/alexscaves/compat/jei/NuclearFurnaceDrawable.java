package com.github.alexmodguy.alexscaves.compat.jei;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class NuclearFurnaceDrawable implements IDrawable {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/gui/nuclear_furnace.png");

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 60;
    }

    // 26.2: GuiGraphics -> GuiGraphicsExtractor; blit now takes (RenderPipeline, Identifier, x, y, u, v, w, h, texW, texH)
    @Override
    public void draw(GuiGraphicsExtractor guiGraphics, int xOffset, int yOffset) {
        int i = xOffset;
        int j = yOffset;
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i, j, 5, 15, getWidth(), getHeight(), 256, 256);
        // Null-guarded because this drawable only regained a caller with the JEI category rewire: the pre-26.2
        // route was IRecipeCategory#getBackground, which JEI removed, so draw() had no call site at all and the
        // raw dereference was dormant. A disconnect or kick clears Minecraft#player before the open recipe
        // screen is swapped out, which is exactly when this would have run with a null player.
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        int ticks = localPlayer == null ? 0 : localPlayer.tickCount;
        int cookPixels = (int) Math.ceil(24 * ((ticks + 40) % 20 / 20F));
        int fillAnimateTime = ticks % 100;
        if(fillAnimateTime < 70){
            int barrelPixels = (int) Math.ceil(14 * (fillAnimateTime / 70F));
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 33, j + 21 + (14 - barrelPixels), 192, (14 - barrelPixels), 15, barrelPixels, 256, 256);
            int wastePixels = 5;
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 8, j + 2 + (52 - wastePixels), 176, 32  + (52 - wastePixels), 16, wastePixels, 256, 256);
        }
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 86, j + 20, 176, 14, cookPixels, 17, 256, 256);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, i + 63, j + 21, 176, 0, 14, 14, 256, 256);

    }
}
