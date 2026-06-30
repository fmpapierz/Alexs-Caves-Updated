package com.github.alexmodguy.alexscaves.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class ColorBlitHelper {

    // TODO(26.2-render): the original implementation hand-built a POSITION_TEX_COLOR quad via Tesselator/BufferUploader
    //  (RenderSystem.setShader / GameRenderer::getPositionTexColorShader are gone in 26.2). These overloads now route
    //  into the new GuiGraphicsExtractor.blit(...) which takes a tint color via ARGB. Behaviour should be equivalent for
    //  simple texture tinting; verify UV/region handling during the render pass.

    public static void blitWithColor(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y,
            int p_283134_, int p_282778_, int width, int height, float r, float g, float b, float a) {
        blitWithColor(guiGraphics, texture, x, y, 0, (float) p_283134_, (float) p_282778_, width,
                height, 256, 256, r, g, b, a);
    }

    public static void blitWithColor(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y,
            int z, float u, float v, int width, int height, int texWidth, int texHeight,
            float r, float g, float b, float a) {
        blit(guiGraphics, texture, x, y, u, v, width, height, width, height, texWidth, texHeight, r, g, b, a);
    }

    public static void blitWithColor(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y,
            int width, int height, float u, float v, int regionW, int regionH, int texWidth,
            int texHeight, float r, float g, float b, float a) {
        blit(guiGraphics, texture, x, y, u, v, width, height, regionW, regionH, texWidth, texHeight, r, g, b, a);
    }

    public static void blitWithColor(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y,
            float u, float v, int width, int height, int texWidth, int texHeight, float r,
            float g, float b, float a) {
        blit(guiGraphics, texture, x, y, u, v, width, height, width, height, texWidth, texHeight, r, g, b, a);
    }

    private static void blit(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y, float u, float v,
            int width, int height, int regionW, int regionH, int texWidth, int texHeight,
            float r, float g, float b, float a) {
        int color = ARGB.colorFromFloat(a, r, g, b);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, regionW, regionH,
                texWidth, texHeight, color);
    }
}
