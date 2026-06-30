package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CaramelCubeModel;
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

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack matrixStackIn) {
        // TODO(26.2-render): was entity.getSlimeSize() -> scale 1/2/4
        // int size = state...; float scaleBy = size == 2 ? 4 : size == 1 ? 2 : 1;
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (was entity.getSlimeSize())
        return TEXTURE_SMALL;
    }

    public Identifier getOutsideTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick outside texture from render state (was entity.getSlimeSize())
        return TEXTURE_SMALL_OUTSIDE;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(LivingEntityRenderState state, boolean normal, boolean translucent, boolean outline) {
        Identifier resourcelocation = this.getTextureLocation(state);
        // TODO(26.2-render): itemEntityTranslucentCull/entityCutoutNoCull removed in 26.2; using closest stock equivalents.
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
            // TODO(26.2-render): submit the translucent "outside" shell model
            // (sepia ? ACRenderTypes.getBookWidget(getOutsideTextureLocation(state), true)
            //        : RenderType.entityTranslucent(getOutsideTextureLocation(state))) when !state.isInvisible
        }
    }
}
