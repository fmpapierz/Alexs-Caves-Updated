package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.GingerbreadManModel;
import com.github.alexmodguy.alexscaves.server.entity.living.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class GingerbreadManRenderer extends MobRenderer<GingerbreadManEntity, LivingEntityRenderState, GingerbreadManModel> {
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
        // TODO(26.2-render): re-add the held-item layer. The old ItemLayer extended
        // ItemInHandLayer<GingerbreadManEntity, GingerbreadManModel> and custom-posed the carried item
        // via gingerbreadMan.getCarryItemProgress; ItemInHandLayer<S, M> now requires
        // S extends ArmedEntityRenderState, so a custom render state is needed first.
        this.addLayer(new TeamOverlayLayer());
        // TODO(26.2-render): LicowitchPossessionLayer must be migrated to RenderLayer<LivingEntityRenderState, M>
        // (it currently parameterizes on the entity type). Re-enable once that layer is ported.
        // Old: this.addLayer(new LicowitchPossessionLayer<>(this));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        // TODO(26.2-render): pick texture from render state. Old logic chose a named texture by
        // entity.getName() (alex/carro/deno/gatetoh/holiday/pinky/plummet/vaky) else
        // TEXTURES_FOR_VARIANT[clamp(entity.getVariant(), 0, MAX_VARIANTS)].
        return TEXTURES_FOR_VARIANT[0];
    }

    // TODO(26.2-render): the old override of setupRotations replicated the vanilla rotation logic but
    // used getFlipDegrees(entity) and entity-specific pose/death/spin-attack/upside-down branches.
    // The 26.2 base setupRotations(S state, PoseStack, float bodyRot, float entityScale) already
    // handles all of this from the render state, so the override was removed.

    class TeamOverlayLayer extends RenderLayer<LivingEntityRenderState, GingerbreadManModel> {

        public TeamOverlayLayer() {
            super(GingerbreadManRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): when entity.isOvenSpawned(), draw the team overlay
            // (RenderType.entityCutoutNoCull(TEXTURE_TEAM_OVERLAY)) tinted by getGingerbreadTeamColor().
            // Needs per-entity oven-spawned flag and team color on a custom render state.
        }
    }
}
