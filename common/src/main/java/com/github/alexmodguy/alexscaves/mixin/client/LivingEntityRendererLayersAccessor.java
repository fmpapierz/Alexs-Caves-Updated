package com.github.alexmodguy.alexscaves.mixin.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** {@code LivingEntityRenderer#addLayer} is protected final in vanilla 26.2, so the layer list is reached directly. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererLayersAccessor<S extends LivingEntityRenderState, M extends EntityModel<? super S>> {

    @Accessor("layers")
    List<RenderLayer<S, M>> ac_getLayers();
}
