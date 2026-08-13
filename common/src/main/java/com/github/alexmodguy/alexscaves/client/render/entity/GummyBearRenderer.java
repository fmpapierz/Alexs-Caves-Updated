package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GummyBearModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACItemInHandLayer;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.GummyBearHeldMobLayer;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.GummyBearEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.GummyColors;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.function.Function;

public class GummyBearRenderer extends MobRenderer<GummyBearEntity, GummyBearRenderer.RenderState, GummyBearModel> implements CustomBookEntityRenderer {
    public static final GummyBearModel OUTSIDE_MODEL = new GummyBearModel(0.0F);
    private static final Identifier TEXTURE_RED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_red.png");
    private static final Identifier TEXTURE_GREEN = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_green.png");
    private static final Identifier TEXTURE_YELLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_yellow.png");
    private static final Identifier TEXTURE_BLUE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_blue.png");
    private static final Identifier TEXTURE_PINK = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_pink.png");
    private static final Identifier TEXTURE_INNARDS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gummy_bear_innards.png");
    private boolean sepia = false;

    public GummyBearRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GummyBearModel(-1.8F), 0.85F);
        this.addLayer(new LayerOutside());
        // The 1.21.1 vanilla ItemInHandLayer, restored through ACItemInHandLayer: the vanilla layer's model bound
        // is invariant and GummyBearModel is typed on LivingEntityRenderState, so it cannot be used directly.
        // ACItemInHandLayer relaxes exactly those bounds and keeps vanilla's hand transform, so the bear holds its
        // item where it always did. Nothing about GummyBearModel had to change: it already implements
        // ArmedModel<LivingEntityRenderState>. RenderState is an ArmedEntityRenderState for this.
        this.addLayer(new ACItemInHandLayer<>(this));
        this.addLayer(new GummyBearHeldMobLayer(this));
        // Raw on purpose: LicowitchPossessionLayer is still declared RenderLayer<LivingEntityRenderState, M>, so it
        // cannot be parameterised against this renderer's own render state. Do not "fix" this to a diamond.
        // The texture function is bound through an explicitly typed local because a method reference against a raw
        // Function parameter would be typed by erasure (Function<Object, Object>) and would not compile.
        Function<LivingEntityRenderState, Identifier> outsideTexture = this::getOutsideTextureLocation;
        this.addLayer(new LicowitchPossessionLayer(this, new GummyBearModel(0.0F), outsideTexture));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(GummyBearEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // MobRenderer does not fill the held-item halves of an ArmedEntityRenderState (only HumanoidMobRenderer
        // does), so the bear's own extract has to, or ACItemInHandLayer would find both hands empty.
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        state.stomachColor = ColorUtil.packColor(entity.getStomachRed(), entity.getStomachGreen(), entity.getStomachBlue(), entity.getStomachAlpha(partialTicks));
        state.outsideTexture = textureForGummyColor(entity.getGummyColor());
        state.heldMob = ACNestedEntityRenderer.extractNested(entity.getHeldMob(), partialTicks);
    }

    /**
     * The per-entity stomach tint. 1.21.1 did this from {@code scale(mob, poseStack, partialTicks)} with
     * {@code this.model.setColor(r, g, b, alpha)}, which multiplied into every vertex inside the model's own
     * {@code renderToBuffer}. That cannot work in 26.2: {@code this.model} is one instance shared by every bear on
     * screen and the Citadel draw is deferred by {@code submitCustomGeometry}, so a colour written onto the model
     * during the submit pass would be the LAST bear's colour by the time anything drew. {@code getModelTint} is the
     * 26.2 hook for exactly this — vanilla {@code ARGB.multiply}s it into the body draw's packed colour, which is
     * the same multiply the old {@code renderToBuffer} performed, and it travels with the draw call.
     */
    @Override
    protected int getModelTint(RenderState state) {
        return state.stomachColor;
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE_INNARDS;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        Identifier resourcelocation = this.getTextureLocation(state);
        if (forceTransparent) {
            return RenderTypes.entityTranslucentCullItemTarget(resourcelocation);
        } else if (isBodyVisible) {
            return sepia ? ACRenderTypes.getBookWidget(resourcelocation, true) : RenderTypes.entityTranslucent(resourcelocation);
        } else {
            return appearGlowing ? RenderTypes.outline(resourcelocation) : null;
        }
    }

    /**
     * Kept on {@code LivingEntityRenderState} rather than narrowed to {@link RenderState} so it still works from
     * outside this renderer: it is handed to {@link LicowitchPossessionLayer} as a
     * {@code Function<LivingEntityRenderState, Identifier>}, and NotorRenderer's hologram path calls it with a state
     * it did not create. States this renderer built carry the texture directly; anything else falls back to the
     * source entity stored on the state by the extract mixin.
     */
    public Identifier getOutsideTextureLocation(LivingEntityRenderState state) {
        if (state instanceof RenderState gummyState) {
            return gummyState.outsideTexture;
        }
        GummyBearEntity entity = ACEntityRenderHelper.source(state, GummyBearEntity.class);
        return entity == null ? TEXTURE_RED : textureForGummyColor(entity.getGummyColor());
    }

    private static Identifier textureForGummyColor(GummyColors gummyColor) {
        switch (gummyColor) {
            case RED:
                return TEXTURE_RED;
            case GREEN:
                return TEXTURE_GREEN;
            case YELLOW:
                return TEXTURE_YELLOW;
            case BLUE:
                return TEXTURE_BLUE;
            case PINK:
                return TEXTURE_PINK;
        }
        return TEXTURE_RED;
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    /**
     * An {@link ArmedEntityRenderState}, not a plain {@code LivingEntityRenderState}, so the bear can carry the
     * two resolved {@code ItemStackRenderState}s {@link ACItemInHandLayer} draws. Widening it costs the other
     * layers nothing: {@code ArmedEntityRenderState} <em>is</em> a {@code LivingEntityRenderState}, so
     * {@link LicowitchPossessionLayer}'s {@code Function<LivingEntityRenderState, Identifier>} and
     * NotorRenderer's hologram path still take it.
     */
    public static class RenderState extends ArmedEntityRenderState {
        /** Packed ARGB stomach colour, extracted with the frame's partial tick (the alpha is interpolated). */
        public int stomachColor = -1;
        public Identifier outsideTexture = TEXTURE_RED;
        public @Nullable ACNestedEntityRenderer.Nested heldMob;
    }

    class LayerOutside extends RenderLayer<RenderState, GummyBearModel> {

        public LayerOutside() {
            super(GummyBearRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            if (!state.isInvisible) {
                Identifier outside = GummyBearRenderer.this.getOutsideTextureLocation(state);
                // 1.21.1's copyPropertiesTo(OUTSIDE_MODEL) copied young/riding/attackTime; 26.2's EntityModel has
                // none of those and GummyBearModel keeps only 'young', so that is all there is left to copy. It is
                // currently inert (nothing writes it, and the draw path is BasicEntityModel#render, which does not
                // read it — see GummyBearModel's own marker); kept so the shell still matches the body if the model
                // rewires it. Read here, where the parent model is posed for THIS state, not inside the lambda.
                boolean young = this.getParentModel().young;
                // OUTSIDE_MODEL is a single static instance shared by every bear on screen (and by NotorRenderer),
                // and submitCustomGeometry defers the draw, so it has to be posed inside the deferred lambda —
                // posing it here would leave every bear's shell drawn with the last bear's pose.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack,
                        sepia ? ACRenderTypes.getBookWidget(outside, true) : RenderTypes.entityTranslucent(outside),
                        OUTSIDE_MODEL, state, lightCoords, -1, () -> {
                            OUTSIDE_MODEL.young = young;
                            OUTSIDE_MODEL.setupAnim(state);
                        }, null);
            }
        }
    }
}
