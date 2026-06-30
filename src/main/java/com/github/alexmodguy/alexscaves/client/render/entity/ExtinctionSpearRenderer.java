package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ExtinctionSpearModel;
import com.github.alexmodguy.alexscaves.server.entity.item.ExtinctionSpearEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public class ExtinctionSpearRenderer extends EntityRenderer<ExtinctionSpearEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/extinction_spear.png");
    private static final ExtinctionSpearModel MODEL = new ExtinctionSpearModel();

    public ExtinctionSpearRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // TODO(26.2-render): reimplement model drawing via SubmitNodeCollector submit pipeline.
    // Old render() rotated by yaw-180 and pitch+90, then drew MODEL with
    // RenderType.entityTranslucent(TEXTURE); setupAnim used entity.tickCount + partialTicks.

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
