package com.github.alexmodguy.alexscaves.citadel.client.model.basic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Citadel's animated model base.
 *
 * <p>26.2 port note: vanilla {@link net.minecraft.client.model.Model} was rebuilt around a
 * {@link ModelPart} {@code root} and its {@code renderToBuffer} is now {@code final} (it renders
 * the root part). Citadel draws its own {@link BasicModelPart} boxes directly, so we supply an
 * empty root to satisfy the super-constructor and expose {@link #render} for renderers to call.
 * Wiring {@link #render} into the new {@code submit} / {@code EntityRenderState} pipeline so the
 * boxes actually draw at runtime is the remaining render-layer work.</p>
 */
public abstract class BasicEntityModel<T extends EntityRenderState> extends EntityModel<T> {
    public int textureWidth = 64;
    public int textureHeight = 32;

    protected BasicEntityModel() {
        this(RenderTypes::entityCutout);
    }

    protected BasicEntityModel(Function<Identifier, RenderType> renderType) {
        super(new ModelPart(List.of(), Map.of()), renderType);
    }

    /**
     * Renders Citadel's custom boxes directly to the given buffer. Renderers should call this
     * instead of the (now final, root-only) {@link net.minecraft.client.model.Model#renderToBuffer}.
     */
    public void render(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLightIn, int packedOverlayIn, int color) {
        this.parts().forEach((part) -> part.render(poseStack, vertexConsumer, packedLightIn, packedOverlayIn, color));
    }

    public abstract Iterable<BasicModelPart> parts();
}
