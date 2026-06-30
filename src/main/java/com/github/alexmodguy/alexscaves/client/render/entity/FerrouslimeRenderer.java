package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.FerrouslimeModel;
import com.github.alexmodguy.alexscaves.server.entity.living.FerrouslimeEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public class FerrouslimeRenderer extends EntityRenderer<FerrouslimeEntity, EntityRenderState> implements CustomBookEntityRenderer {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/ferrouslime.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/ferrouslime_eyes.png");
    private static final Identifier TEXTURE_GEL = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/ferrouslime_gel.png");
    public static final FerrouslimeModel FERROUSLIME_MODEL = new FerrouslimeModel();
    private boolean sepia = false;

    public FerrouslimeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // TODO(26.2-render): reimplement ferrouslime drawing via SubmitNodeCollector submit pipeline.
    // Old render() drew one FERROUSLIME_MODEL head per entity.getHeadCount() (each offset/orbiting,
    // body+eyes textures), then a procedural translucent gel cube (renderGel) plus animated gel spikes
    // (renderGelSpikes) built from raw VertexConsumer addVertex calls. Hurt-flash tint came from
    // entity.hurtTime/deathTime. The sepia flag swapped render types to ACRenderTypes.getBookWidget.
    // All of this raw-quad/cube geometry must be ported to the 26.2 submit pipeline and a custom
    // render state (per-entity head count / sizes / hurt flag). See git history for the full helpers.

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        sepia = sepiaFlag;
    }
}
