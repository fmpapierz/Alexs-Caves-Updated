package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

// TODO(26.2-render): BlockEntityWithoutLevelRenderer (ISTER) was removed in 26.2. Custom in-hand/GUI item rendering now
// goes through the SpecialModelRenderer pipeline (net.minecraft.client.renderer.special.SpecialModelRenderer /
// NoDataSpecialModelRenderer, registered via SpecialModelRenderers and referenced from the item model JSON). The
// per-item render logic that lived here in 1.21.1 (CAVE_MAP, GALENA_GAUNTLET, RESISTOR_SHIELD, PRIMITIVE_CLUB,
// LIMESTONE_SPEAR, EXTINCTION_SPEAR, SIREN_LIGHT, RAYGUN, SEA_STAFF, ORTHOLANCE, COPPER_VALVE, BEHOLDER, DREADBOW,
// GOBTHUMPER, SHOT_GUM, SUGAR_STAFF, FROSTMINT_SPEAR) drove the layered models below via Model#renderToBuffer into a
// MultiBufferSource, used ItemRenderer foil/static-render helpers and the EntityRenderDispatcher for the nested dreadbow
// arrow. MultiBufferSource, ItemRenderer, BlockEntityWithoutLevelRenderer and the dispatcher's render(entity,...) entry
// were all removed/changed. The texture/model constants are preserved below so the behaviour can be re-expressed as one
// or more SpecialModelRenderers in a later runtime pass.
public class ACItemstackRenderer {
    private static final Identifier GALENA_GAUNTLET_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/galena_gauntlet.png");
    private static final Identifier GALENA_GAUNTLET_RED_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/galena_gauntlet_red.png");
    private static final Identifier GALENA_GAUNTLET_BLUE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/galena_gauntlet_blue.png");
    private static final GalenaGauntletModel GALENA_GAUNTLET_RIGHT_MODEL = new GalenaGauntletModel(false);
    private static final GalenaGauntletModel GALENA_GAUNTLET_LEFT_MODEL = new GalenaGauntletModel(true);
    private static final Identifier RESISTOR_SHIELD_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/resistor_shield.png");
    private static final Identifier RESISTOR_SHIELD_RED_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/resistor_shield_red.png");
    private static final Identifier RESISTOR_SHIELD_BLUE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/resistor_shield_blue.png");
    private static final ResistorShieldModel RESISTOR_SHIELD_MODEL = new ResistorShieldModel();
    private static final Identifier PRIMITIVE_CLUB_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/primitive_club.png");
    private static final PrimitiveClubModel PRIMITIVE_CLUB_MODEL = new PrimitiveClubModel();
    private static final Identifier LIMESTONE_SPEAR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/limestone_spear.png");
    private static final LimestoneSpearModel LIMESTONE_SPEAR_MODEL = new LimestoneSpearModel();
    private static final Identifier EXTINCTION_SPEAR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/extinction_spear.png");
    private static final ExtinctionSpearModel EXTINCTION_SPEAR_MODEL = new ExtinctionSpearModel();
    private static final Identifier SIREN_LIGHT_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/siren_light.png");
    private static final Identifier SIREN_LIGHT_COLOR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/siren_light_color.png");
    private static final SirenLightModel SIREN_LIGHT_MODEL = new SirenLightModel();
    private static final Identifier RAYGUN_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raygun/raygun.png");
    private static final Identifier RAYGUN_ACTIVE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raygun/raygun_active.png");
    private static final Identifier RAYGUN_BLUE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raygun/raygun_blue.png");
    private static final Identifier RAYGUN_BLUE_ACTIVE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/raygun/raygun_blue_active.png");
    private static final RaygunModel RAYGUN_MODEL = new RaygunModel();
    private static final Identifier SEA_STAFF_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/sea_staff.png");
    private static final SeaStaffModel SEA_STAFF_MODEL = new SeaStaffModel();
    private static final Identifier ORTHOLANCE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/deep_one/ortholance.png");
    private static final OrtholanceModel ORTHOLANCE_MODEL = new OrtholanceModel();
    private static final Identifier COPPER_VALVE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/copper_valve.png");
    private static final CopperValveModel COPPER_VALVE_MODEL = new CopperValveModel();
    private static final BeholderModel BEHOLDER_MODEL = new BeholderModel();
    private static final Identifier BEHOLDER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/beholder.png");
    private static final Identifier BEHOLDER_TEXTURE_EYE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/beholder_eye.png");
    private static final Identifier DREADBOW_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/dreadbow.png");
    private static final Identifier DREADBOW_TEXTURE_EYE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/dreadbow_eye.png");
    private static final Identifier DREADBOW_TEXTURE_EYE_PERFECT = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/dreadbow_eye_perfect.png");
    private static final DreadbowModel DREADBOW_MODEL = new DreadbowModel();
    private static final GobthumperModel GOBTHUMPER_MODEL = new GobthumperModel();
    private static final Identifier GOBTHUMPER_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gobthumper.png");
    private static final Identifier GOBTHUMPER_JELLY_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gobthumper_jelly.png");
    private static final Identifier SHOT_GUM_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/shot_gum.png");
    private static final Identifier SHOT_GUM_GLASS_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/shot_gum_glass.png");
    private static final ShotGumModel SHOT_GUM_MODEL = new ShotGumModel();
    private static final Identifier SUGAR_STAFF_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sugar_staff.png");
    private static final SugarStaffModel SUGAR_STAFF_MODEL = new SugarStaffModel();
    private static final Identifier FROSTMINT_SPEAR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/frostmint_spear.png");
    private static final FrostmintSpearModel FROSTMINT_SPEAR_MODEL = new FrostmintSpearModel();

    public static boolean sepiaFlag = false;

    private Entity renderedDreadbowArrow = null;

    public ACItemstackRenderer() {
    }

    // TODO(26.2-render): former BlockEntityWithoutLevelRenderer#renderByItem entry point. Re-express as a
    // SpecialModelRenderer#submit (PoseStack + SubmitNodeCollector + transform context). See class-level note for the
    // full list of per-item behaviours that need porting.
    public void renderByItem(ItemStack itemStackIn, ItemDisplayContext transformType, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int combinedLightIn, int combinedOverlayIn) {
        // intentionally stubbed for compile-first; see class-level TODO(26.2-render).
    }
}
