package com.github.alexmodguy.alexscaves.client.gui;

import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Tinted texture blits. Pre-26.2 these hand-built a POSITION_TEX_COLOR quad through
 * {@code Tesselator}/{@code BufferUploader}, because {@code GuiGraphics#blit} took no colour; 26.2 removed that
 * path along with {@code GameRenderer::getPositionTexColorShader}, and gave
 * {@code GuiGraphicsExtractor#blit} a packed-ARGB tint, so every overload here funnels into that.
 *
 * <p>The swap is exact rather than approximate, on both halves the original set up by hand:</p>
 * <ul>
 *   <li><b>Pipeline.</b> {@code RenderPipelines.GUI_TEXTURED} is built from the {@code core/position_tex_color}
 *   shader with {@code BlendFunction.TRANSLUCENT} — the same shader the original selected, and the same blend
 *   its {@code RenderSystem.enableBlend()} turned on. The alpha tint therefore still works, which is the only
 *   reason this class exists: its one live caller ({@link ACAdvancementTabs}) cross-fades two whole advancement
 *   backgrounds by alpha.</li>
 *   <li><b>UVs.</b> Vanilla's {@code blit(pipeline, texture, x, y, u, v, w, h, srcW, srcH, texW, texH, colour)}
 *   spans {@code x..x+w} / {@code y..y+h} with {@code u0 = u/texW}, {@code u1 = (u+srcW)/texW} (v likewise) —
 *   the same arithmetic the old private helper did before handing four corners to the buffer.</li>
 * </ul>
 */
public class ColorBlitHelper {

    public static void blitWithColor(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y,
            int u, int v, int width, int height, float r, float g, float b, float a) {
        blitWithColor(guiGraphics, texture, x, y, 0, (float) u, (float) v, width,
                height, 256, 256, r, g, b, a);
    }

    /**
     * NOTE(26.2-render): {@code z} is accepted and ignored — there is nowhere left to put it. A 26.2 GUI has no
     * per-quad depth at all: {@code guiGraphics.pose()} is a {@code Matrix3x2fStack}, and {@code BlitRenderState}
     * carries only that 2D matrix. Layering is decided by submission order inside {@code GuiRenderState}, which
     * pushes an overlapping element onto a higher node automatically, with
     * {@code GuiGraphicsExtractor#nextStratum} as the one manual lift. Harmless as things stand: the only route
     * into this overload is the one above, which passes 0.
     */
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
        // packColor takes the arguments in the old renderToBuffer order and truncates each channel exactly as the
        // original's (int) (r * 255) did. ARGB.colorFromFloat is alpha-FIRST and one transposition away from
        // drawing every one of these blits fully transparent.
        int color = ColorUtil.packColor(r, g, b, a);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, regionW, regionH,
                texWidth, texHeight, color);
    }
}
