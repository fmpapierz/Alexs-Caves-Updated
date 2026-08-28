package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.LecternBookColorAccessor;
import net.minecraft.client.renderer.blockentity.state.LecternRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Carries the AC book colours {@link LecternRendererMixin} extracts through to the submit pass. */
@Mixin(LecternRenderState.class)
public class LecternRenderStateMixin implements LecternBookColorAccessor {

    @Unique
    private boolean acCustomBookColors;
    @Unique
    private int acBookBindingColor;
    @Unique
    private int acBookPageColor;

    @Override
    public boolean acHasCustomBookColors() {
        return acCustomBookColors;
    }

    @Override
    public void acSetCustomBookColors(boolean custom, int bindingColor, int pageColor) {
        this.acCustomBookColors = custom;
        this.acBookBindingColor = bindingColor;
        this.acBookPageColor = pageColor;
    }

    @Override
    public int acGetBookBindingColor() {
        return acBookBindingColor;
    }

    @Override
    public int acGetBookPageColor() {
        return acBookPageColor;
    }
}
