package com.github.alexmodguy.alexscaves.fabric.mixin.client;

import com.github.alexmodguy.alexscaves.client.gui.book.ACBookRenderer;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds AC's cave-book picture-in-picture renderer to {@code GuiRenderer}'s pool.
 *
 * <p>NeoForge has {@code RegisterPictureInPictureRenderersEvent} for this; Fabric has no equivalent, and the
 * pool is built once in the constructor from an immutable map, so the renderer has to be appended to the
 * constructor's list argument. The list vanilla passes is itself immutable, hence the copy.</p>
 */
@Mixin(GuiRenderer.class)
public class GuiRendererPictureInPictureMixin {

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static List<PictureInPictureRenderer<?>> ac_addBookRenderer(List<PictureInPictureRenderer<?>> renderers) {
        List<PictureInPictureRenderer<?>> withBook = new ArrayList<>(renderers);
        withBook.add(new ACBookRenderer());
        return withBook;
    }
}
