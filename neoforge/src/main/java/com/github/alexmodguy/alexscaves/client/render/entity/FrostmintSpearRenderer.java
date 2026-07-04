package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.FrostmintSpearModel;
import com.github.alexmodguy.alexscaves.server.entity.item.FrostmintSpearEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public class FrostmintSpearRenderer extends EntityRenderer<FrostmintSpearEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/frostmint_spear.png");
    private static final FrostmintSpearModel MODEL = new FrostmintSpearModel();

    public FrostmintSpearRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // TODO(26.2-render): reimplement model drawing via SubmitNodeCollector submit pipeline.
    // Old render() rotated by yaw-180 and pitch+90, then drew MODEL with
    // RenderType.entityCutoutNoCull(TEXTURE); setupAnim used entity.tickCount + partialTicks.

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
