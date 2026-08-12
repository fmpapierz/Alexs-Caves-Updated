package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.citadel.client.model.AdvancedEntityModel;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessedByLicowitch;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.function.Function;

/**
 * The magenta halo a licowitch's victim wears while possessed. Attached to five unrelated renderers
 * (candicorn, caniac, caramel cube, gumbeeper, gummy bear) plus the gingerbread man, so it stays typed on plain
 * {@link LivingEntityRenderState}: narrowing it would stop every one of those renderers from being able to add
 * it. The possession id therefore comes off the render-state source-entity duck
 * ({@link ACEntityRenderHelper#source}) rather than an extracted flag — exactly what that escape hatch exists
 * for — and the replacement-texture hook, which pre-26.2 was a {@code Function<T entity, Identifier>}, is a
 * {@code Function<LivingEntityRenderState, Identifier>} that the parent renderers already satisfy with their own
 * state-based texture getters.
 */
public class LicowitchPossessionLayer<M extends AdvancedEntityModel<LivingEntityRenderState>> extends RenderLayer<LivingEntityRenderState, M> {

    private final RenderLayerParent<LivingEntityRenderState, M> parent;
    private AdvancedEntityModel<LivingEntityRenderState> replacementModel;
    private Function<LivingEntityRenderState, Identifier> replacementTexture;

    public LicowitchPossessionLayer(RenderLayerParent<LivingEntityRenderState, M> renderLayerParent) {
        super(renderLayerParent);
        this.parent = renderLayerParent;
    }

    public LicowitchPossessionLayer(RenderLayerParent<LivingEntityRenderState, M> renderLayerParent, Function<LivingEntityRenderState, Identifier> replacementTexture) {
        super(renderLayerParent);
        this.parent = renderLayerParent;
        this.replacementTexture = replacementTexture;
    }

    public LicowitchPossessionLayer(RenderLayerParent<LivingEntityRenderState, M> renderLayerParent, AdvancedEntityModel<LivingEntityRenderState> replacementModel, Function<LivingEntityRenderState, Identifier> replacementTexture) {
        super(renderLayerParent);
        this.parent = renderLayerParent;
        this.replacementModel = replacementModel;
        this.replacementTexture = replacementTexture;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
        Identifier texture = this.replacementTexture != null ? this.replacementTexture.apply(state) : parentTexture(state);
        submitPossession(poseStack, submitNodeCollector, lightCoords, state, this.getParentModel(), this.replacementModel, texture);
    }

    /**
     * The overlay itself, split out so a renderer whose render state has been narrowed below
     * {@link LivingEntityRenderState} (and which therefore cannot add this layer — {@code RenderLayerParent} is
     * invariant in its state type) can still draw it from a layer of its own. The gingerbread man is that case:
     * it needs an {@code ArmedEntityRenderState} for its carried item.
     *
     * @param replacementModel drawn instead of {@code parentModel} when non-null. Pre-26.2 this path also ran
     *                         {@code copyPropertiesTo} before re-animating; that method copied {@code young} /
     *                         {@code riding} / {@code attackTime}, all of which moved onto the render state in
     *                         26.2, so the {@code setupAnim(state)} below subsumes it.
     */
    public static void submitPossession(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords,
                                        LivingEntityRenderState state,
                                        AdvancedEntityModel<LivingEntityRenderState> parentModel,
                                        @Nullable AdvancedEntityModel<LivingEntityRenderState> replacementModel,
                                        @Nullable Identifier texture) {
        if (texture == null) {
            return;
        }
        LivingEntity entity = ACEntityRenderHelper.source(state, LivingEntity.class);
        if (!(entity instanceof PossessedByLicowitch possessed) || possessed.getPossessedByLicowitchId() == -1) {
            return;
        }
        if (possessed.getPossessingLicowitch(entity.level()) == null) {
            return;
        }
        final AdvancedEntityModel<LivingEntityRenderState> model = replacementModel != null ? replacementModel : parentModel;
        float possessAlpha = (float) (0.35F + (1F + Math.sin(state.ageInTicks * 0.2F)) * 0.15F);
        PostEffectRegistry.renderEffectForNextTick(ClientProxy.PURPLE_WITCH_SHADER);
        // submitCustomGeometry DEFERS both draws and the model is a single shared instance, so it has to be
        // re-posed inside the deferred lambda or every possessed mob on screen draws with the last one's pose.
        // (This is also what the pre-26.2 replacement-model branch did by hand with setupAnim.)
        Runnable pose = () -> model.setupAnim(state);
        // packColor is (r, g, b, a). The 1.21.1 port of this line read packColor(possessAlpha, 1.0F, 0.3F, 1.0F),
        // i.e. the 1.20.1 renderToBuffer(..., 1.0F, 0.3F, 1.0F, possessAlpha) arguments rotated by one — an opaque
        // yellow-green instead of a pulsing magenta. Restored to the 1.20.1 colour.
        ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(texture),
                model, state, lightCoords, ColorUtil.packColor(1.0F, 0.3F, 1.0F, possessAlpha), pose, null);
        ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getPurpleWitch(texture),
                model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1.0F), pose, null);
    }

    /**
     * The parent renderer's own texture, the pre-26.2 {@code RenderLayer#getTextureLocation(entity)} that 26.2
     * deleted. {@code RenderLayerParent} exposes only {@code getModel()}, and {@code getTextureLocation} lives on
     * {@code LivingEntityRenderer} — which every parent of this layer is.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private @Nullable Identifier parentTexture(LivingEntityRenderState state) {
        return this.parent instanceof LivingEntityRenderer renderer ? ((LivingEntityRenderer) renderer).getTextureLocation(state) : null;
    }
}
