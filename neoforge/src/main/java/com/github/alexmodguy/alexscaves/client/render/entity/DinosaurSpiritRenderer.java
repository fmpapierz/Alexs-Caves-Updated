package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GrottoceratopsModel;
import com.github.alexmodguy.alexscaves.client.model.SubterranodonModel;
import com.github.alexmodguy.alexscaves.client.model.TremorsaurusModel;
import com.github.alexmodguy.alexscaves.server.entity.item.DinosaurSpiritEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public class DinosaurSpiritRenderer extends EntityRenderer<DinosaurSpiritEntity, EntityRenderState> {

    private static final Identifier SUBTERRANODON_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/subterranodon.png");
    private static final Identifier TREMORSAURUS_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/tremorsaurus.png");
    private static final Identifier GROTTOCERATOPS_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/grottoceratops.png");
    private static final SubterranodonModel SUBTERRANODON_MODEL = new SubterranodonModel();
    private static final TremorsaurusModel TREMORSAURUS_MODEL = new TremorsaurusModel();
    private static final GrottoceratopsModel GROTTOCERATOPS_MODEL = new GrottoceratopsModel();

    public DinosaurSpiritRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // TODO(26.2-render): reimplement dinosaur-spirit drawing via SubmitNodeCollector submit pipeline.
    // Old render() chose one of SUBTERRANODON/TREMORSAURUS/GROTTOCERATOPS model+texture based on
    // entity.getDinosaurType(), faced the using player (grottoceratops) or used the entity view rot,
    // animated via model.animateSpirit(entity, partialTick) and drew with ACRenderTypes.getRedGhost(...)
    // at a fade-in alpha (entity.getFadeIn). See git history for the per-type branches.

    public Identifier getTextureLocation(EntityRenderState state) {
        return SUBTERRANODON_TEXTURE;
    }
}
