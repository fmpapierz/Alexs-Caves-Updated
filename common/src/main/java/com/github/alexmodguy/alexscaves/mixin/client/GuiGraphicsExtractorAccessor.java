package com.github.alexmodguy.alexscaves.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reaches {@code GuiGraphicsExtractor.guiRenderState}, which is private and has no getter.
 *
 * <p>Submitting a picture-in-picture state means calling {@code GuiRenderState#addPicturesInPictureState},
 * and vanilla only exposes typed front doors for its OWN state types ({@code book}, {@code skin},
 * {@code entity}, …). A mod's own state type has no such door. An accessor mixin serves both loaders from one
 * file, where an access transformer would have needed a NeoForge AT and a Fabric access widener kept in step.</p>
 */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorAccessor {

    @Accessor("guiRenderState")
    GuiRenderState ac_getGuiRenderState();
}
