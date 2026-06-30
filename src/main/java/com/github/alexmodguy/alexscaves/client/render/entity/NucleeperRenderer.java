package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NucleeperModel;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.NucleeperEnergySwirlLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.NucleeperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class NucleeperRenderer extends MobRenderer<NucleeperEntity, LivingEntityRenderState, NucleeperModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_glow.png");
    private static final Identifier TEXTURE_GLASS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_glass.png");
    private static final Identifier TEXTURE_BUTTONS_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_buttons_0.png");
    private static final Identifier TEXTURE_BUTTONS_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_buttons_1.png");
    private static final Identifier TEXTURE_BUTTONS_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_buttons_2.png");
    private static final Identifier TEXTURE_EXPLODE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_explode.png");


    public NucleeperRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new NucleeperModel(0.0F), 0.8F);
        this.addLayer(new LayerGlow());
        this.addLayer(new NucleeperEnergySwirlLayer(this));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    // TODO(26.2-render): the old render() override drew the green siren-light double cone
    //  (ACRenderTypes.getNucleeperLights) while the head was closing. Re-add via the submit pipeline
    //  using per-entity close-progress / siren-angle state.

    class LayerGlow extends RenderLayer<LivingEntityRenderState, NucleeperModel> {

        public LayerGlow() {
            super(NucleeperRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): re-submit the glow (ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW) pulsing alpha),
            //  glass (RenderType.entityTranslucent(TEXTURE_GLASS)), animated button overlay (TEXTURE_BUTTONS_0/1/2),
            //  and explode overlay (TEXTURE_EXPLODE tinted by explode progress) via submitNodeCollector.submitModel.
        }
    }
}
