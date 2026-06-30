package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.FloaterModel;
import com.github.alexmodguy.alexscaves.server.entity.item.FloaterEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public class FloaterRenderer extends EntityRenderer<FloaterEntity, EntityRenderState> {

    private static final FloaterModel FLOATER_MODEL = new FloaterModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/floater.png");

    public FloaterRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // TODO(26.2-render): reimplement model drawing via SubmitNodeCollector submit pipeline.
    // Old render() drew FLOATER_MODEL with ACRenderTypes.getGhostly(TEXTURE) after rotating
    // 180 on X and translating up 1.5; setupAnim used entity.tickCount + partialTicks.

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
