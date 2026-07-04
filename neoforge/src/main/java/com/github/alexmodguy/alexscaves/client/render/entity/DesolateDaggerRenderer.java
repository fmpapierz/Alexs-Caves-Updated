package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.server.entity.item.DesolateDaggerEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

public class DesolateDaggerRenderer extends EntityRenderer<DesolateDaggerEntity, EntityRenderState> {

    public DesolateDaggerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // TODO(26.2-render): reimplement dagger item-model drawing via SubmitNodeCollector submit pipeline.
    // Old render() animated a stab offset, rotated by entity yaw/pitch + a 45deg bias, and drew
    // entity.daggerRenderStack's BakedModel quads into Sheets.translucentItemSheet() with a computed
    // alpha and red overlay. BakedModel.getQuads / putBulkData based quad rendering must be ported to
    // the 26.2 item render-state pipeline. See git history for the full quad-drawing helpers.

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
