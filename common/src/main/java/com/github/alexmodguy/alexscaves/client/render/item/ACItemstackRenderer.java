package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.model.basic.BasicEntityModel;
import com.github.alexmodguy.alexscaves.client.model.*;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.misc.CaveMapRenderHelper;
import com.github.alexmodguy.alexscaves.server.item.CaveMapItem;
import com.github.alexmodguy.alexscaves.server.item.DreadbowItem;
import com.github.alexmodguy.alexscaves.server.item.GalenaGauntletItem;
import com.github.alexmodguy.alexscaves.server.item.RaygunItem;
import com.github.alexmodguy.alexscaves.server.item.ResistorShieldItem;
import com.github.alexmodguy.alexscaves.server.item.ShotGumItem;
import com.github.alexmodguy.alexscaves.server.misc.ACDataComponentRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * 26.2 replacement for the old {@code ACItemstackRenderer} (a {@code BlockEntityWithoutLevelRenderer}/ISTER).
 * The per-item 3D render logic is re-expressed against the {@link SubmitNodeCollector} submit pipeline and driven
 * from {@link ACSpecialItemRenderer} (a {@code minecraft:special} model renderer). Each item applies its base
 * (context-independent) transform, animates its Citadel model, and submits one custom-geometry draw per texture
 * layer. Per-display-context tweaks now live in the item model JSON {@code display} block; the flat inventory
 * sprites that some items used in GUI are handled purely in JSON (see the {@code items/} defs).
 */
public class ACItemstackRenderer {
    /** Drawn when an icon_item carries no ICON_LOCATION component (should not happen via the advancement JSONs). */
    private static final Identifier DEFAULT_ICON_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/advancement/icon/icon_default.png");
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

    private static final Identifier CAVE_MAP_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/item/cave_map.png");
    private static final Identifier CAVE_MAP_LOADING_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/item/cave_map_loading.png");

    private static final int WHITE = -1;

    /**
     * The display-only arrow drawn on the dreadbow's string, rebuilt whenever the nocked ammo changes type.
     * Static and reused exactly as pre-26.2: it is never added to a level, so there is at most one of these
     * alive at a time no matter how many dreadbows are on screen.
     */
    private static Entity renderedDreadbowArrow = null;

    private ACItemstackRenderer() {
    }

    private static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    private static float ageInTicks(float partialTick) {
        return Minecraft.getInstance().player == null ? 0F : Minecraft.getInstance().player.tickCount + partialTick;
    }

    /** Submits one custom-geometry draw of {@code model} (a Citadel model that renders via its own render(), not root()). */
    private static void layer(SubmitNodeCollector col, PoseStack pose, RenderType renderType, BasicEntityModel<?> model, int light, int overlay, int color) {
        col.submitCustomGeometry(pose, renderType, (p, vertexConsumer) -> {
            PoseStack ps = new PoseStack();
            ps.last().pose().set(p.pose());
            ps.last().normal().set(p.normal());
            model.render(ps, vertexConsumer, light, overlay, color);
        });
    }

    /**
     * Renders a single custom AC item into the submit pipeline. {@code id} is the item registry path passed from the
     * {@code minecraft:special} model JSON. The canonical (context-independent) base transform from the 1.21.1 ISTER is
     * applied here; the model JSON {@code display} block handles per-context placement.
     */
    public static void submit(String id, ItemStack stack, PoseStack poseStack, SubmitNodeCollector col, int light, int overlay, boolean foil) {
        float partialTick = partialTick();
        float age = ageInTicks(partialTick);
        switch (id) {
            case "raygun" -> {
                float useAmount = RaygunItem.getLerpedUseTime(stack, partialTick) / 5F;
                float pulseAlpha = useAmount * (0.25F + 0.25F * (float) (1F + Math.sin(age * 0.8F)));
                poseStack.pushPose();
                poseStack.translate(0.5F, 1.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                poseStack.scale(0.9F, 0.9F, 0.9F);
                RAYGUN_MODEL.setupAnim(null, useAmount, age, 0, 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(RAYGUN_TEXTURE), RAYGUN_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), RAYGUN_MODEL, light, overlay, WHITE);
                layer(col, poseStack, ACRenderTypes.getEyesAlphaEnabled(RAYGUN_ACTIVE_TEXTURE), RAYGUN_MODEL, light, overlay, ARGB.colorFromFloat(pulseAlpha, 1F, 1F, 1F));
                poseStack.popPose();
            }
            case "galena_gauntlet" -> {
                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(-90));
                poseStack.mulPose(Axis.YP.rotationDegrees(-180));
                float openAmount = GalenaGauntletItem.getLerpedUseTime(stack, partialTick) / 5F;
                float closeAmount = 1F - openAmount;
                GALENA_GAUNTLET_RIGHT_MODEL.setupAnim(null, openAmount, 0, age, 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(GALENA_GAUNTLET_TEXTURE), GALENA_GAUNTLET_RIGHT_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), GALENA_GAUNTLET_RIGHT_MODEL, light, overlay, WHITE);
                layer(col, poseStack, ACRenderTypes.getEyesAlphaEnabled(GALENA_GAUNTLET_BLUE_TEXTURE), GALENA_GAUNTLET_RIGHT_MODEL, light, overlay, ARGB.colorFromFloat(openAmount, 1F, 1F, 1F));
                layer(col, poseStack, ACRenderTypes.getEyesAlphaEnabled(GALENA_GAUNTLET_RED_TEXTURE), GALENA_GAUNTLET_RIGHT_MODEL, light, overlay, ARGB.colorFromFloat(closeAmount, 1F, 1F, 1F));
                poseStack.popPose();
            }
            case "resistor_shield" -> {
                poseStack.pushPose();
                poseStack.translate(0, 0.25F, 0.125F);
                float useProgress = Math.min(10F, ResistorShieldItem.getLerpedUseTime(stack, partialTick)) / 10F;
                float switchProgress = ResistorShieldItem.getLerpedSwitchTime(stack, partialTick) / 5F;
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                RESISTOR_SHIELD_MODEL.setupAnim(null, useProgress, switchProgress, 0, 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(RESISTOR_SHIELD_TEXTURE), RESISTOR_SHIELD_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), RESISTOR_SHIELD_MODEL, light, overlay, WHITE);
                layer(col, poseStack, ACRenderTypes.getEyesAlphaEnabled(RESISTOR_SHIELD_RED_TEXTURE), RESISTOR_SHIELD_MODEL, light, overlay, ARGB.colorFromFloat(switchProgress, 1F, 1F, 1F));
                layer(col, poseStack, ACRenderTypes.getEyesAlphaEnabled(RESISTOR_SHIELD_BLUE_TEXTURE), RESISTOR_SHIELD_MODEL, light, overlay, ARGB.colorFromFloat(1F - switchProgress, 1F, 1F, 1F));
                poseStack.popPose();
            }
            case "siren_light" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 1.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                SIREN_LIGHT_MODEL.resetToDefaultPose();
                layer(col, poseStack, RenderTypes.entityCutout(SIREN_LIGHT_TEXTURE), SIREN_LIGHT_MODEL, light, overlay, WHITE);
                // Opaque green. The pre-26.2 call was renderToBuffer(..., r=0, g=1, b=0, a=1); ARGB.colorFromFloat
                // takes ALPHA FIRST, so transcribing those four floats in order gives alpha 0 - the lens layer
                // drew perfectly transparent.
                layer(col, poseStack, RenderTypes.entityTranslucent(SIREN_LIGHT_COLOR_TEXTURE), SIREN_LIGHT_MODEL, light, overlay, ARGB.colorFromFloat(1F, 0F, 1F, 0F));
                poseStack.popPose();
            }
            case "copper_valve" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 1.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                COPPER_VALVE_MODEL.resetToDefaultPose();
                layer(col, poseStack, RenderTypes.entityCutout(COPPER_VALVE_TEXTURE), COPPER_VALVE_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "beholder" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 1.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                BEHOLDER_MODEL.setupAnim(null, 0.0F, 45F, age, 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(BEHOLDER_TEXTURE), BEHOLDER_MODEL, light, overlay, WHITE);
                layer(col, poseStack, RenderTypes.eyes(BEHOLDER_TEXTURE_EYE), BEHOLDER_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "gobthumper" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 1.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                GOBTHUMPER_MODEL.setupAnim(null, 0.0F, 0.0F, 0.0F, 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(GOBTHUMPER_TEXTURE), GOBTHUMPER_MODEL, light, overlay, WHITE);
                layer(col, poseStack, RenderTypes.entityTranslucent(GOBTHUMPER_JELLY_TEXTURE), GOBTHUMPER_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "shot_gum" -> {
                float shootProgress = ShotGumItem.getLerpedShootTime(stack, partialTick) / 5F;
                poseStack.pushPose();
                poseStack.translate(0.5F, 1.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                poseStack.scale(0.8F, 0.8F, 0.8F);
                SHOT_GUM_MODEL.setupAnim(null, shootProgress, ShotGumItem.getGumballsLeft(stack), ShotGumItem.getLerpedCrankAngle(stack, partialTick), 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(SHOT_GUM_TEXTURE), SHOT_GUM_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), SHOT_GUM_MODEL, light, overlay, WHITE);
                layer(col, poseStack, RenderTypes.entityTranslucent(SHOT_GUM_GLASS_TEXTURE), SHOT_GUM_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "primitive_club" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -1.15F, -0.1F);
                layer(col, poseStack, RenderTypes.entityCutout(PRIMITIVE_CLUB_TEXTURE), PRIMITIVE_CLUB_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), PRIMITIVE_CLUB_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "limestone_spear" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -0.85F, -0.1F);
                layer(col, poseStack, RenderTypes.entityCutout(LIMESTONE_SPEAR_TEXTURE), LIMESTONE_SPEAR_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), LIMESTONE_SPEAR_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "extinction_spear" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -0.85F, -0.1F);
                EXTINCTION_SPEAR_MODEL.resetToDefaultPose();
                layer(col, poseStack, RenderTypes.entityCutout(EXTINCTION_SPEAR_TEXTURE), EXTINCTION_SPEAR_MODEL, 240, overlay, WHITE);
                layer(col, poseStack, RenderTypes.entityTranslucent(EXTINCTION_SPEAR_TEXTURE), EXTINCTION_SPEAR_MODEL, 240, overlay, WHITE);
                poseStack.popPose();
            }
            case "frostmint_spear" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -0.85F, -0.1F);
                FROSTMINT_SPEAR_MODEL.resetToDefaultPose();
                layer(col, poseStack, RenderTypes.entityCutout(FROSTMINT_SPEAR_TEXTURE), FROSTMINT_SPEAR_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "sea_staff" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -0.5F, 0);
                layer(col, poseStack, RenderTypes.entityCutout(SEA_STAFF_TEXTURE), SEA_STAFF_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), SEA_STAFF_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "ortholance" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -1.1F, 0);
                layer(col, poseStack, RenderTypes.entityCutout(ORTHOLANCE_TEXTURE), ORTHOLANCE_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), ORTHOLANCE_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "sugar_staff" -> {
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-180));
                poseStack.translate(0, -1.0F, 0);
                SUGAR_STAFF_MODEL.setupAnim(null, 0.0F, 0.0F, age, 0, 0);
                layer(col, poseStack, RenderTypes.entityCutout(SUGAR_STAFF_TEXTURE), SUGAR_STAFF_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), SUGAR_STAFF_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "dreadbow" -> {
                float pullAmount = DreadbowItem.getPullingAmount(Minecraft.getInstance().level, stack, partialTick);
                boolean using = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isUsingItem()
                        && Minecraft.getInstance().player.getUseItem() == stack;
                if (!using) pullAmount = 0;
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.translate(-0.1F, -0.45F, 0.35F - pullAmount * 0.3F);
                poseStack.mulPose(Axis.YP.rotationDegrees(-7));
                DREADBOW_MODEL.setupAnim(null, pullAmount, age, 0, 0, 0);
                // Before the bow itself, as pre-26.2: translateToBowString reads the pose setupAnim just built.
                submitNockedArrow(stack, poseStack, col, partialTick, pullAmount, light, using);
                layer(col, poseStack, RenderTypes.entityCutout(DREADBOW_TEXTURE), DREADBOW_MODEL, light, overlay, WHITE);
                if (foil) layer(col, poseStack, RenderTypes.entityGlint(), DREADBOW_MODEL, light, overlay, WHITE);
                Identifier eyeTexture = DreadbowItem.getPerfectShotTicks(stack) > 0 ? DREADBOW_TEXTURE_EYE_PERFECT : DREADBOW_TEXTURE_EYE;
                layer(col, poseStack, RenderTypes.eyes(eyeTexture), DREADBOW_MODEL, light, overlay, WHITE);
                poseStack.popPose();
            }
            case "icon_item" -> submitIcon(stack, poseStack, col, light);
            case "effect_item" -> submitEffect(stack, poseStack, col, light);
            //ItemTransform mirrors only translation.x and rotation.y/z, so the left-hand offset cannot come from the
            //display block - it needs its own id, dispatched by the display_context select in items/cave_map.json
            case "cave_map" -> submitCaveMap(stack, poseStack, col, light, -0.15F);
            case "cave_map_left" -> submitCaveMap(stack, poseStack, col, light, 0.15F);
            default -> {
                // unknown id: nothing to draw (avoids missing-texture placeholder)
            }
        }
    }

    // ---------------- dreadbow: the arrow nocked on the string ----------------

    /**
     * Draws the ammo the dreadbow is currently drawing back, sitting on the bowstring.
     *
     * <p>The arrow is a display-only entity built from the type the item last shot ({@code LastUsedArrowType}
     * in its custom data) and never added to a level, so a fresh one is only needed when that type changes.
     * Three 26.2 details:</p>
     * <ul>
     *   <li>{@code EntityType#create} takes an {@link EntitySpawnReason} now.</li>
     *   <li>{@code Entity#getId()} THROWS while the id is still its default 0, and extract passes reach it.
     *       This entity never gets one from a level, so it is given a stable non-zero id up front, exactly as
     *       {@code EntityWidget} and {@code HologramProjectorBlockRenderer} have to.</li>
     *   <li>{@code EntityRenderDispatcher#render} is gone: rendering is extract-then-submit, and the light no
     *       longer travels as an argument but on the render state, which is what the third
     *       {@code ACNestedEntityRenderer#extract} overload sets. The dimmed light for a convertible (plain,
     *       un-tipped) arrow is the pre-26.2 value unchanged -- it fades to black as the bow is drawn, which
     *       is how the dreadbow shows the arrow being corrupted.</li>
     * </ul>
     *
     * <p>Submitted through the dispatcher directly rather than {@link ACNestedEntityRenderer#submit}: that
     * method also suppresses the level pass's own draw of the entity, which only makes sense for a real
     * passenger or held mob. This arrow exists nowhere but here, so there is nothing to suppress -- and
     * blocking it would leave a stale UUID in {@code ClientProxy.blockedEntityRenders} that nothing ever
     * consumes. The camera comes from the same mixin-captured state a nested draw uses, and is null outside
     * the level's entity pass (the GUI, where the dreadbow draws as a flat sprite anyway); there, the bow
     * still draws and only the arrow is skipped.</p>
     */
    private static void submitNockedArrow(ItemStack stack, PoseStack poseStack, SubmitNodeCollector col, float partialTick,
                                          float pullAmount, int light, boolean using) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!using || pullAmount <= 0 || minecraft.level == null) {
            return;
        }
        EntityType<?> type = DreadbowItem.getTypeOfArrow(stack);
        if (type == null) {
            return;
        }
        if (renderedDreadbowArrow == null || renderedDreadbowArrow.getType() != type) {
            renderedDreadbowArrow = type.create(minecraft.level, EntitySpawnReason.MOB_SUMMONED);
            if (renderedDreadbowArrow == null) {
                return;
            }
            int seed = type.getDescriptionId().hashCode();
            renderedDreadbowArrow.setId(seed == 0 ? 1 : seed);
        }
        CameraRenderState camera = ACNestedEntityRenderer.currentCamera();
        if (camera == null) {
            return;
        }
        int arrowLight = DreadbowItem.isConvertibleArrow(renderedDreadbowArrow) ? Math.round(240 * (1F - pullAmount)) : light;
        EntityRenderState arrowState = ACNestedEntityRenderer.extract(renderedDreadbowArrow, partialTick, arrowLight);
        if (arrowState == null) {
            return;
        }
        poseStack.pushPose();
        DREADBOW_MODEL.translateToBowString(poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        // The pre-26.2 code applied the left/right-hand yaw a second time here, on top of the bow's own; the
        // right-hand value is the one this renderer's base transform matches (the display block mirrors it for
        // the left hand, which is why the base transform is not conditional any more).
        poseStack.mulPose(Axis.YP.rotationDegrees(-7));
        poseStack.translate(0, 0.0F, 0.75F);
        minecraft.getEntityRenderDispatcher().submit(arrowState, camera, 0.0D, 0.0D, 0.0D, poseStack, col);
        poseStack.popPose();
    }

    // ---------------- icon_item / effect_item: flat quads used as advancement icons ----------------

    /**
     * Draws the texture named by {@link ACDataComponentRegistry#ICON_LOCATION} as a flat quad. This is what backs
     * AC's bespoke advancement icon PNGs now that {@code citadel:icon_item} is gone.
     */
    private static void submitIcon(ItemStack stack, PoseStack poseStack, SubmitNodeCollector col, int light) {
        Identifier texture = stack.getOrDefault(ACDataComponentRegistry.ICON_LOCATION.get(), DEFAULT_ICON_TEXTURE);
        poseStack.pushPose();
        poseStack.translate(0, 0, 0.5F);
        col.submitCustomGeometry(poseStack, RenderTypes.text(texture), (pose, buffer) ->
                flatQuad(buffer, pose, 0.0F, 1.0F, 0.0F, 1.0F, light));
        poseStack.popPose();
    }

    /**
     * The held/framed cave map. First person is handled by the hand renderer on each loader (it needs the display
     * context, which a {@code minecraft:special} renderer never receives), and the GUI/ground cases are routed to the
     * flat model by the {@code minecraft:display_context} select in {@code items/cave_map.json} - so what reaches here
     * is third person and item frames, matching the 1.21.1 {@code heldIn3d} branch.
     */
    private static void submitCaveMap(ItemStack stack, PoseStack poseStack, SubmitNodeCollector col, int light, float xOffset) {
        boolean loading = CaveMapItem.isLoading(stack);
        boolean done = CaveMapItem.isFilled(stack) && !loading;
        if (done && AlexsCaves.CLIENT_CONFIG.caveMapsVisibleInThirdPerson.get()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.translate(xOffset, 0.25F, 0.05F);
            poseStack.scale(1.5F, 1.5F, 1.5F);
            CaveMapRenderHelper.renderCaveMap(poseStack, col, light, stack, true);
            poseStack.popPose();
            return;
        }
        Identifier texture = loading ? CAVE_MAP_LOADING_TEXTURE : CAVE_MAP_TEXTURE;
        poseStack.pushPose();
        poseStack.translate(0, 0, 0.5F);
        col.submitCustomGeometry(poseStack, RenderTypes.text(texture), (pose, buffer) ->
                flatQuad(buffer, pose, 0.0F, 1.0F, 0.0F, 1.0F, light));
        poseStack.popPose();
    }

    /** Draws the mob-effect sprite named by {@link ACDataComponentRegistry#DISPLAY_EFFECT} as a flat quad. */
    private static void submitEffect(ItemStack stack, PoseStack poseStack, SubmitNodeCollector col, int light) {
        ResourceKey<MobEffect> key = stack.get(ACDataComponentRegistry.DISPLAY_EFFECT.get());
        if (key == null) {
            return;
        }
        Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.get(key).orElse(null);
        if (effect == null) {
            return;
        }
        Identifier spriteId = Hud.getMobEffectSprite(effect);
        TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(spriteId);
        poseStack.pushPose();
        poseStack.translate(0, 0, 0.5F);
        col.submitCustomGeometry(poseStack, RenderTypes.text(sprite.atlasLocation()), (pose, buffer) ->
                flatQuad(buffer, pose, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(), light));
        poseStack.popPose();
    }

    /**
     * A unit quad in the x/y plane at z=0, matching the {@code POSITION_COLOR_TEX_LIGHTMAP} format of
     * {@link RenderTypes#text}.
     */
    private static void flatQuad(VertexConsumer buffer, PoseStack.Pose pose, float u0, float u1, float v0, float v1, int light) {
        buffer.addVertex(pose, 1.0F, 1.0F, 0.0F).setColor(255, 255, 255, 255).setUv(u1, v0).setLight(light);
        buffer.addVertex(pose, 0.0F, 1.0F, 0.0F).setColor(255, 255, 255, 255).setUv(u0, v0).setLight(light);
        buffer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(255, 255, 255, 255).setUv(u0, v1).setLight(light);
        buffer.addVertex(pose, 1.0F, 0.0F, 0.0F).setColor(255, 255, 255, 255).setUv(u1, v1).setLight(light);
    }
}
