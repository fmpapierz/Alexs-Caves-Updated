package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CaramelCubeModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.CaramelCubeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class CaramelCubeRenderer extends MobRenderer<CaramelCubeEntity, LivingEntityRenderState, CaramelCubeModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE_SMALL = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/caramel_cube_small.png");
    private static final Identifier TEXTURE_SMALL_OUTSIDE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/caramel_cube_small_outside.png");
    private static final Identifier TEXTURE_MEDIUM = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/caramel_cube_medium.png");
    private static final Identifier TEXTURE_MEDIUM_OUTSIDE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/caramel_cube_medium_outside.png");
    private static final Identifier TEXTURE_LARGE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/caramel_cube_large.png");
    private static final Identifier TEXTURE_LARGE_OUTSIDE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/caramel_cube/caramel_cube_large_outside.png");
    private boolean sepia = false;

    public CaramelCubeRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new CaramelCubeModel(), 0.65F);
        this.addLayer(new LayerOutside());
        this.addLayer(new LicowitchPossessionLayer<>(this, this::getOutsideTextureLocation));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    /**
     * The slime size drives the scale and both texture sets. It is read off the source entity rather than a
     * custom render-state subclass because {@link LicowitchPossessionLayer} is hard-typed on
     * {@code RenderLayer<LivingEntityRenderState, M>} (and its texture function on {@code LivingEntityRenderState}),
     * so narrowing this renderer's state type would stop that shared layer — used by four other renderers — from
     * being addable here. Size is a discrete, rarely-changing value, so reading it in the submit pass is safe.
     */
    private static int slimeSize(LivingEntityRenderState state) {
        CaramelCubeEntity entity = ACEntityRenderHelper.source(state, CaramelCubeEntity.class);
        return entity == null ? 0 : entity.getSlimeSize();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
        int size = slimeSize(state);
        float scaleBy = size == 2 ? 4 : size == 1 ? 2 : 1;
        matrixStackIn.scale(scaleBy, scaleBy, scaleBy);
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        switch (slimeSize(state)) {
            case 1:
                return TEXTURE_MEDIUM;
            case 2:
                return TEXTURE_LARGE;
            default:
                return TEXTURE_SMALL;
        }
    }

    public Identifier getOutsideTextureLocation(LivingEntityRenderState state) {
        switch (slimeSize(state)) {
            case 1:
                return TEXTURE_MEDIUM_OUTSIDE;
            case 2:
                return TEXTURE_LARGE_OUTSIDE;
            default:
                return TEXTURE_SMALL_OUTSIDE;
        }
    }

    @Nullable
    @Override
    protected RenderType getRenderType(LivingEntityRenderState state, boolean normal, boolean translucent, boolean outline) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (translucent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (normal) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityCutout(resourcelocation);
        } else {
            return outline ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    class LayerOutside extends RenderLayer<LivingEntityRenderState, CaramelCubeModel> {

        public LayerOutside() {
            super(CaramelCubeRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            if (!state.isInvisible) {
                CaramelCubeModel model = this.getParentModel();
                Identifier outside = CaramelCubeRenderer.this.getOutsideTextureLocation(state);
                // The shell is the SAME model as the body, drawn again translucent. submitCustomGeometry defers the
                // draw, and the parent model is one shared instance, so the per-entity squish/jump pose is re-applied
                // inside the deferred lambda — exactly what vanilla's ModelFeatureRenderer does for the body's
                // submitModel. Without it every cube on screen would draw its shell with the last cube's pose.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                        sepia ? ACRenderTypes.getBookWidget(outside, true) : RenderTypes.entityTranslucent(outside),
                        model, state, lightCoords, -1, () -> model.setupAnim(state), null);
            }
        }
    }
}
