package com.github.alexmodguy.alexscaves.client.gui.book;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import com.github.alexmodguy.alexscaves.client.render.ACRenderDebug;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;

/**
 * Draws the cave book — model, pages, and every widget on them — into the picture-in-picture texture that the
 * GUI then blits. Modelled on vanilla's {@code GuiBookModelRenderer}.
 *
 * <p>Registration is per-loader: NeoForge has {@code RegisterPictureInPictureRenderersEvent}, Fabric has no
 * equivalent and appends this through a {@code GuiRenderer} constructor mixin.</p>
 */
public class ACBookRenderer extends PictureInPictureRenderer<ACBookRenderState> {

    @Override
    public Class<ACBookRenderState> getRenderStateClass() {
        return ACBookRenderState.class;
    }

    @Override
    protected void renderToTexture(ACBookRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        ACRenderDebug.log("book/renderToTexture", "region=" + state.x0() + "," + state.y0() + ".." + state.x1() + "," + state.y1()
                + " openGui=" + state.openGuiAmount() + " openBook=" + state.openBookAmount()
                + " bookScale=" + state.bookScale() + " flip=" + state.flip());
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        state.screen().renderBook(state, poseStack, submitNodeCollector);
    }

    /**
     * The base class centres horizontally and puts the origin at {@code getTranslateY} — its default is the
     * bottom edge. The book positions itself from the screen centre, so hand it the centre.
     */
    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "alexscaves cave book";
    }
}
