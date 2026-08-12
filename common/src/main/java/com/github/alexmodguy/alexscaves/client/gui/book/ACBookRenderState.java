package com.github.alexmodguy.alexscaves.client.gui.book;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

import javax.annotation.Nullable;

/**
 * Everything the cave book needs to draw itself, captured during the screen's extract pass.
 *
 * <p>26.2 renders 3D content in a GUI by drawing it to an offscreen texture and blitting that
 * ({@link PictureInPictureRenderState}); the book model, its pages and every widget on them are 3D content,
 * posed on the curved page of an animated model. Vanilla's enchanting-table book uses the same machinery via
 * {@code GuiBookModelRenderState}, but that record carries only an open/flip pair, so AC needs its own.</p>
 *
 * <p>The region is the whole screen: the book is positioned in screen coordinates by its own transform, and
 * clipping it to a smaller rectangle would cut off the page contents as they swing.</p>
 */
public record ACBookRenderState(CaveBookScreen screen,
                                float openGuiAmount,
                                float openBookAmount,
                                float pageAngle,
                                float pageUp,
                                float pageFlipBump,
                                float flip,
                                float bookScale,
                                float mouseLeanX,
                                float mouseLeanY,
                                float ageInTicks,
                                int mouseX,
                                int mouseY,
                                float partialTick,
                                int x0,
                                int y0,
                                int x1,
                                int y1,
                                float scale,
                                @Nullable ScreenRectangle scissorArea,
                                @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {

    public ACBookRenderState(CaveBookScreen screen, float openGuiAmount, float openBookAmount, float pageAngle,
                             float pageUp, float pageFlipBump, float flip, float bookScale, float mouseLeanX,
                             float mouseLeanY, float ageInTicks, int mouseX, int mouseY, float partialTick,
                             int x0, int y0, int x1, int y1) {
        this(screen, openGuiAmount, openBookAmount, pageAngle, pageUp, pageFlipBump, flip, bookScale, mouseLeanX,
                mouseLeanY, ageInTicks, mouseX, mouseY, partialTick, x0, y0, x1, y1, 1.0F, null,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null));
    }
}
