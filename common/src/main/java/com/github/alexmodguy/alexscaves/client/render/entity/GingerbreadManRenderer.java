package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GingerbreadManModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.LicowitchPossessionLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;

import javax.annotation.Nullable;
import java.util.Locale;

public class GingerbreadManRenderer extends MobRenderer<GingerbreadManEntity, GingerbreadManRenderer.RenderState, GingerbreadManModel> {
    private static final Identifier[] TEXTURES_FOR_VARIANT = new Identifier[GingerbreadManEntity.MAX_VARIANTS + 1];
    private static final Identifier TEXTURE_ALEX = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_alex.png");
    private static final Identifier TEXTURE_CARRO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_carro.png");
    private static final Identifier TEXTURE_DENO = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_deno.png");
    private static final Identifier TEXTURE_GATETOH = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_gatetoh.png");
    private static final Identifier TEXTURE_HOLIDAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_holiday.png");
    private static final Identifier TEXTURE_PINKY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_pinky.png");
    private static final Identifier TEXTURE_PLUMMET = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_plummet.png");
    private static final Identifier TEXTURE_VAKY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_vaky.png");
    private static final Identifier TEXTURE_BLANK = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_blank.png");
    private static final Identifier TEXTURE_TEAM_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_team_overlay.png");

    static {
        for (int i = 0; i <= GingerbreadManEntity.MAX_VARIANTS; i++) {
            TEXTURES_FOR_VARIANT[i] = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gingerbread_man/gingerbread_man_" + i + ".png");
        }
    }

    public GingerbreadManRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new GingerbreadManModel(), 0.25F);
        this.addLayer(new ItemLayer());
        this.addLayer(new TeamOverlayLayer());
        this.addLayer(new PossessionLayer());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(GingerbreadManEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // MobRenderer does not fill the held-item halves of an ArmedEntityRenderState (only HumanoidMobRenderer
        // does), so ItemLayer would find both hands empty without this.
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        state.customNameLower = entity.hasCustomName() ? entity.getName().getString().toLowerCase(Locale.ROOT) : null;
        state.variant = entity.getVariant();
        state.ovenSpawned = entity.isOvenSpawned();
        state.teamColor = entity.getGingerbreadTeamColor();
        state.carryItemProgress = entity.getCarryItemProgress(partialTicks);
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        String name = state.customNameLower;
        if (name != null) {
            if (name.contains("alex")) {
                return TEXTURE_ALEX;
            } else if (name.contains("carro")) {
                return TEXTURE_CARRO;
            } else if (name.contains("deno")) {
                return TEXTURE_DENO;
            } else if (name.contains("gatetoh")) {
                return TEXTURE_GATETOH;
            } else if (name.contains("holiday")) {
                return TEXTURE_HOLIDAY;
            } else if (name.contains("pinky")) {
                return TEXTURE_PINKY;
            } else if (name.contains("plummet")) {
                return TEXTURE_PLUMMET;
            } else if (name.contains("vaky")) {
                return TEXTURE_VAKY;
            }
        }
        return TEXTURES_FOR_VARIANT[Mth.clamp(state.variant, 0, GingerbreadManEntity.MAX_VARIANTS)];
    }

    /**
     * Vanilla's own rotation logic with one deliberate difference, which is the entire reason this override
     * exists: the death flip is about <b>X</b>, not Z. A gingerbread man is a flat biscuit, so it face-plants
     * forwards instead of toppling sideways. Everything else here is the 26.2 base body, driven off the render
     * state (the 1.21.1 original read {@code tickCount} / {@code deathTime} / {@code getXRot} off the entity, all
     * of which {@code ageInTicks}, {@code deathTime} and {@code xRot} already carry, partial tick included).
     *
     * <p>Not calling {@code super} also matches the pre-26.2 behaviour of AC's magnetic body rotation, which is
     * injected at the return of the base {@code setupRotations} and so is skipped for a mob that replaces it.</p>
     */
    @Override
    protected void setupRotations(RenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        if (this.isShaking(state)) {
            bodyRot += (float) (Math.cos(Mth.floor(state.ageInTicks) * 3.25D) * Math.PI * (double) 0.4F);
        }
        if (!state.hasPose(Pose.SLEEPING)) {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        }
        if (state.deathTime > 0.0F) {
            float f = (state.deathTime - 1.0F) / 20.0F * 1.6F;
            f = Mth.sqrt(f);
            if (f > 1.0F) {
                f = 1.0F;
            }
            poseStack.mulPose(Axis.XP.rotationDegrees(f * this.getFlipDegrees()));
        } else if (state.isAutoSpinAttack) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F - state.xRot));
            poseStack.mulPose(Axis.YP.rotationDegrees(state.ageInTicks * -75.0F));
        } else if (state.hasPose(Pose.SLEEPING)) {
            Direction direction = state.bedOrientation;
            float f1 = direction != null ? sleepDirectionToRotation(direction) : bodyRot;
            poseStack.mulPose(Axis.YP.rotationDegrees(f1));
            poseStack.mulPose(Axis.ZP.rotationDegrees(this.getFlipDegrees()));
            poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
        } else if (state.isUpsideDown) {
            // The /entityScale is 26.2 vanilla's; the 1.20.1-era override this came from predates it and is
            // identical at the gingerbread man's scale of 1.
            poseStack.translate(0.0F, (state.boundingBoxHeight + 0.1F) / entityScale, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    private static float sleepDirectionToRotation(Direction p_115329_) {
        switch (p_115329_) {
            case SOUTH:
                return 90.0F;
            case WEST:
                return 0.0F;
            case NORTH:
                return 270.0F;
            case EAST:
                return 180.0F;
            default:
                return 0.0F;
        }
    }

    public static class RenderState extends ArmedEntityRenderState {
        /** Lower-cased custom name, or null when unnamed — drives the eight easter-egg skins. */
        public @Nullable String customNameLower;
        /** GingerbreadManEntity#getVariant(). */
        public int variant;
        /** GingerbreadManEntity#isOvenSpawned() — only oven-baked ones wear a team colour. */
        public boolean ovenSpawned;
        /** GingerbreadManEntity#getGingerbreadTeamColor(), bare RGB. */
        public int teamColor;
        /** GingerbreadManEntity#getCarryItemProgress(partialTick): 0 arms down, 1 item held out front. */
        public float carryItemProgress;
    }

    class TeamOverlayLayer extends RenderLayer<RenderState, GingerbreadManModel> {

        public TeamOverlayLayer() {
            super(GingerbreadManRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            if (state.ovenSpawned) {
                GingerbreadManModel model = this.getParentModel();
                int color = state.teamColor;
                float r = (float) ((color & 0xFF0000) >> 16) / 255.0F;
                float g = (float) ((color & 0xFF00) >> 8) / 255.0F;
                float b = (float) ((color & 0xFF) >> 0) / 255.0F;
                // entityCutoutNoCull -> entityCutout (26.2's cutout type is the no-cull one). submitCustomGeometry
                // defers, and the parent model is shared by every gingerbread man on screen, so re-pose in the
                // deferred lambda.
                ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE_TEAM_OVERLAY),
                        model, state, lightCoords, ColorUtil.packColor(r, g, b, 1.0F), () -> model.setupAnim(state), null);
            }
        }
    }

    /**
     * {@link LicowitchPossessionLayer} is typed on plain {@code LivingEntityRenderState} because five other
     * renderers share it, and {@code RenderLayerParent} is invariant, so it cannot be added to a renderer whose
     * state is narrowed to {@link RenderState}. This thin layer delegates to its static half instead.
     */
    class PossessionLayer extends RenderLayer<RenderState, GingerbreadManModel> {

        public PossessionLayer() {
            super(GingerbreadManRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            LicowitchPossessionLayer.submitPossession(poseStack, submitNodeCollector, lightCoords, state,
                    this.getParentModel(), null, GingerbreadManRenderer.this.getTextureLocation(state));
        }
    }

    /**
     * The carried item. Pre-26.2 this extended {@code ItemInHandLayer} and replaced {@code renderArmWithItem}
     * outright; 26.2's {@code ItemInHandLayer<S, M>} demands {@code M extends EntityModel<S> & ArmedModel<S>} with
     * an <em>invariant</em> S, which no Citadel model can satisfy (they are all typed on
     * {@code LivingEntityRenderState} so their {@code setupAnim} can read the source entity off the state). Same
     * shape as {@code DeepOneRenderer.DeepOneItemInHandLayer}: a plain RenderLayer that submits the two
     * {@code ItemStackRenderState}s the extract phase resolved. The pose maths below is the 1.21.1 original's,
     * unchanged — note it never used vanilla's (1, 2, -10)/16 hand offsets.
     */
    class ItemLayer extends RenderLayer<RenderState, GingerbreadManModel> {

        public ItemLayer() {
            super(GingerbreadManRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            submitArmWithItem(state, state.rightHandItemState, HumanoidArm.RIGHT, poseStack, submitNodeCollector, lightCoords);
            submitArmWithItem(state, state.leftHandItemState, HumanoidArm.LEFT, poseStack, submitNodeCollector, lightCoords);
        }

        private void submitArmWithItem(RenderState state, ItemStackRenderState item, HumanoidArm humanoidArm, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords) {
            if (item.isEmpty()) {
                return;
            }
            float carryItemProgress = state.carryItemProgress;
            boolean flag = humanoidArm == HumanoidArm.LEFT;
            poseStack.pushPose();
            this.getParentModel().translateToHand(state, humanoidArm, poseStack);
            poseStack.translate(0.2F * (flag ? 1F : -1F), -0.05F + 0.1F * carryItemProgress, -0.15F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-160.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(20.0F * carryItemProgress * (flag ? 1F : -1F)));
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(carryItemProgress * 90F));
            poseStack.translate(0, 0, -0.1F * carryItemProgress);
            item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
    }
}
