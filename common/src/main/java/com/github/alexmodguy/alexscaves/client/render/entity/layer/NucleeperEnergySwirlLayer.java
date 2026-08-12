package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NucleeperModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.living.NucleeperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class NucleeperEnergySwirlLayer extends EnergySwirlLayer<LivingEntityRenderState, NucleeperModel> {
    private static final Identifier POWER_LOCATION = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nucleeper/nucleeper_charged.png");
    private final NucleeperModel model = new NucleeperModel(1.0F);

    public NucleeperEnergySwirlLayer(RenderLayerParent<LivingEntityRenderState, NucleeperModel> renderer) {
        super(renderer);
    }

    /**
     * Vanilla's {@code EnergySwirlLayer#submit} draws {@link #model()} through {@code submitModel}, which renders
     * {@code Model#root()} -- empty on a Citadel model -- so inherited it would compile and draw nothing. This is
     * otherwise vanilla's own body: same {@code order(1)}, same energy-swirl type and scroll offsets, same
     * NO_OVERLAY and same -8355712 tint.
     */
    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        if (!this.isPowered(state)) {
            return;
        }
        float t = state.ageInTicks;
        NucleeperModel swirlModel = this.model();
        // submitCustomGeometry DEFERS the draw and this swirl model is a single instance shared by every nucleeper
        // on screen, so it has to be posed inside the deferred lambda -- otherwise all of them draw with the last
        // one's pose. (submitModel does exactly this for vanilla models: ModelFeatureRenderer calls setupAnim
        // immediately before renderToBuffer.) It replaces the 1.21.1 prepareMobModel/copyPropertiesTo/setupAnim
        // trio, since the AC model rebuilds its whole pose from the entity.
        ACEntityRenderHelper.submit(submitNodeCollector.order(1), poseStack,
                RenderTypes.energySwirl(this.getTextureLocation(), this.xOffset(t) % 1.0F, t * 0.01F % 1.0F),
                swirlModel, lightCoords, OverlayTexture.NO_OVERLAY, -8355712, () -> swirlModel.setupAnim(state));
    }

    /**
     * The 1.21.1 base class read {@code PowerableMob#isPowered} off the entity itself; 26.2 hands layers a render
     * state only. NucleeperModel is typed {@code EntityModel<LivingEntityRenderState>} and EnergySwirlLayer's
     * bound is invariant ({@code M extends EntityModel<S>}), so this layer cannot be re-typed onto a custom state
     * subclass -- hence the source-entity escape hatch rather than an extracted flag.
     */
    @Override
    protected boolean isPowered(LivingEntityRenderState state) {
        NucleeperEntity entity = ACEntityRenderHelper.source(state, NucleeperEntity.class);
        return entity != null && entity.isPowered();
    }

    @Override
    protected float xOffset(float f) {
        return f * 0.01F;
    }

    @Override
    protected Identifier getTextureLocation() {
        return POWER_LOCATION;
    }

    @Override
    protected NucleeperModel model() {
        return this.model;
    }
}
