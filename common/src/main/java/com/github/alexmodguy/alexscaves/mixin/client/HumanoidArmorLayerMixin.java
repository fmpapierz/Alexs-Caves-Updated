package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.layered.ACModelLayers;
import com.github.alexmodguy.alexscaves.client.model.layered.DarknessArmorModel;
import com.github.alexmodguy.alexscaves.client.model.layered.DivingArmorModel;
import com.github.alexmodguy.alexscaves.client.model.layered.GingerbreadArmorModel;
import com.github.alexmodguy.alexscaves.client.model.layered.HazmatArmorModel;
import com.github.alexmodguy.alexscaves.client.model.layered.PrimordialArmorModel;
import com.github.alexmodguy.alexscaves.client.model.layered.RainbounceArmorModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.item.CustomArmorPostRender;
import com.github.alexmodguy.alexscaves.server.item.DarknessArmorItem;
import com.github.alexmodguy.alexscaves.server.item.DivingArmorItem;
import com.github.alexmodguy.alexscaves.server.item.GingerbreadArmorItem;
import com.github.alexmodguy.alexscaves.server.item.HazmatArmorItem;
import com.github.alexmodguy.alexscaves.server.item.PrimordialArmorItem;
import com.github.alexmodguy.alexscaves.server.item.RainbounceBootsItem;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws EVERY AC armour set. Vanilla's own path cannot: 26.2 takes the model and texture from the EQUIPPABLE
 * component's asset id via {@code EquipmentClientInfo}/{@code EquipmentLayerRenderer}, AC ships no
 * {@code assets/alexscaves/equipment/*.json}, and {@code EquipmentLayerRenderer.renderLayers} early-returns on an
 * empty layer list — so an AC armour piece drew <em>nothing at all</em>, with no warning and no missing-texture
 * line. That silently cost primordial, hazmat, diving and gingerbread (15 of 17 pieces); darkness and rainbounce
 * only ever appeared because they are tagged {@link CustomArmorPostRender} and this mixin already drew them.
 *
 * <p>Supplying the equipment JSONs would not have been enough on its own. AC's armour models are custom
 * {@link HumanoidModel} subclasses baked at 128x128 (64x64 for diving) with crests, flaps, tanks and hoses at
 * texOffs far outside vanilla's 64x32 armour layout, so on vanilla's per-slot {@code ArmorModelSet} box model the
 * textures would render as garbage. Substituting the model is a NeoForge-only extension hook
 * ({@code IClientItemExtensions#getHumanoidArmorModel}) with no Fabric equivalent, so the draw has to happen here,
 * in {@code :common}, where both loaders get it.</p>
 *
 * <p>{@link CustomArmorPostRender} now selects only the non-standard RENDER TYPE — darkness (translucent body plus
 * an emissive glow overlay) and rainbounce (tesla-bulb at full bright). The other four sets take the ordinary
 * {@code armorCutoutNoCull} draw that {@code EquipmentLayerRenderer} would have made, just with AC's model.</p>
 *
 * <p>26.2 rewrote the layer completely:
 * {@code renderArmorPiece(PoseStack, MultiBufferSource, LivingEntity, EquipmentSlot, int, HumanoidModel, 6 floats)}
 * became {@code renderArmorPiece(PoseStack, SubmitNodeCollector, ItemStack, EquipmentSlot, int, S)}, {@code ArmorItem}
 * and {@code ArmorMaterial#layers()} are gone, and the model + texture now come from the EQUIPPABLE component's
 * asset id through {@code EquipmentClientInfo}/{@code EquipmentLayerRenderer}. {@code setPartVisibility} is gone
 * too — vanilla bakes one model per slot into an {@link net.minecraft.client.renderer.entity.ArmorModelSet} instead
 * — so the per-slot masking the AC single-layer models rely on is reproduced here.</p>
 *
 * <p>The models are baked here rather than pulled from {@code ACArmorRenderProperties}: that class lives in the
 * NeoForge module (it implements {@code IClientItemExtensions}) and is unreachable from {@code :common}, which is
 * where this draw has to live to work on both loaders.</p>
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin extends RenderLayer {

    @Unique
    private static final Identifier AC_DARKNESS_ARMOR = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/darkness_armor.png");
    @Unique
    private static final Identifier AC_DARKNESS_ARMOR_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/darkness_armor_glow.png");
    @Unique
    private static final Identifier AC_RAINBOUNCE_BOOTS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/rainbounce_boots.png");
    // The _0/_1 split is the 1.21.1 getArmorTexture convention these sets were authored against: _1 is the
    // leggings sheet, _0 everything else.
    @Unique
    private static final Identifier AC_PRIMORDIAL = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/primordial_armor_0.png");
    @Unique
    private static final Identifier AC_PRIMORDIAL_LEGS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/primordial_armor_1.png");
    @Unique
    private static final Identifier AC_HAZMAT = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/hazmat_suit_0.png");
    @Unique
    private static final Identifier AC_HAZMAT_LEGS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/hazmat_suit_1.png");
    @Unique
    private static final Identifier AC_DIVING = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/diving_suit_0.png");
    @Unique
    private static final Identifier AC_DIVING_LEGS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/diving_suit_1.png");
    @Unique
    private static final Identifier AC_GINGERBREAD = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/gingerbread_armor_0.png");
    @Unique
    private static final Identifier AC_GINGERBREAD_LEGS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/gingerbread_armor_1.png");

    @Unique
    private static EntityModelSet alexscaves$bakedFrom;
    @Unique
    private static DarknessArmorModel alexscaves$darknessArmorModel;
    @Unique
    private static RainbounceArmorModel alexscaves$rainbounceArmorModel;
    @Unique
    private static PrimordialArmorModel alexscaves$primordialArmorModel;
    @Unique
    private static HazmatArmorModel alexscaves$hazmatArmorModel;
    @Unique
    private static DivingArmorModel alexscaves$divingArmorModel;
    @Unique
    private static GingerbreadArmorModel alexscaves$gingerbreadArmorModel;

    public HumanoidArmorLayerMixin(RenderLayerParent renderLayerParent) {
        super(renderLayerParent);
    }

    @Inject(
            method = {"Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"},
            at = @At(value = "HEAD"),
            remap = true,
            cancellable = true
    )
    private void ac_renderArmorPiece(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, ItemStack itemStack, EquipmentSlot equipmentSlot, int lightCoords, HumanoidRenderState state, CallbackInfo ci) {
        Item item = itemStack.getItem();
        HumanoidModel model = ac_modelFor(item);
        if (model == null) {
            return;
        }
        ci.cancel();
        Equippable equippable = itemStack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot() != equipmentSlot) {
            return;
        }
        // The entity is not on the render state in 26.2; the models' withAnimations still need it for the
        // cape/flap/hose sway, so it comes off the AC duck EntityRendererExtractMixin fills in at extract time.
        LivingEntity wearer = ACEntityRenderHelper.source(state, LivingEntity.class);
        // submitCustomGeometry DEFERS: these models are shared statics, so posing them here would leave every
        // deferred draw on screen using the LAST wearer's pose. Pose inside the lambda instead.
        Runnable pose = () -> {
            model.setupAnim(state);
            if (wearer != null) {
                if (model instanceof DarknessArmorModel darknessModel) {
                    darknessModel.withAnimations(wearer);
                } else if (model instanceof PrimordialArmorModel primordialModel) {
                    primordialModel.withAnimations(wearer);
                } else if (model instanceof HazmatArmorModel hazmatModel) {
                    hazmatModel.withAnimations(wearer);
                }
            }
            ac_setPartVisibility(model, equipmentSlot);
        };
        boolean foil = itemStack.hasFoil();
        if (item instanceof DarknessArmorItem) {
            ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(AC_DARKNESS_ARMOR), model, lightCoords, 1, pose);
            if (foil) {
                // 1.21.1 folded the glint into the base draw with VertexMultiConsumer(entityGlintDirect, …);
                // 26.2 has no multi-consumer on the submit pipeline, so it is a second ordered draw exactly as
                // vanilla's own EquipmentLayerRenderer does it. entityGlintDirect became armorEntityGlint.
                ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.armorEntityGlint(), model, lightCoords, 2, pose);
            }
            ac_submitArmor(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(AC_DARKNESS_ARMOR_GLOW), model, 240, 3, pose);
        } else if (item instanceof RainbounceBootsItem) {
            ac_submitArmor(submitNodeCollector, poseStack, ACRenderTypes.getTeslaBulb(AC_RAINBOUNCE_BOOTS), model, 240, 1, pose);
            if (foil) {
                ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.armorEntityGlint(), model, 240, 2, pose);
            }
        } else {
            // The four ordinary sets: exactly the draw EquipmentLayerRenderer would have made, but with AC's model.
            ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.armorCutoutNoCull(ac_textureFor(item, equipmentSlot)), model, lightCoords, 1, pose);
            if (foil) {
                ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.armorEntityGlint(), model, lightCoords, 2, pose);
            }
        }
    }

    /**
     * One deferred draw of an AC armour model. {@code submitModel} is not usable here: it re-runs
     * {@code Model#setupAnim} itself at draw time, which resets the pose and would wipe the per-slot visibility
     * mask and {@code withAnimations} work that {@code pose} applies.
     */
    @Unique
    private static void ac_submitArmor(SubmitNodeCollector collector, PoseStack poseStack, RenderType renderType, HumanoidModel model, int light, int order, Runnable pose) {
        collector.order(order).submitCustomGeometry(poseStack, renderType, (p, vertexConsumer) -> {
            pose.run();
            PoseStack ps = new PoseStack();
            // set() copies pose, normal AND trustedNormals; a bare pose copy leaves an identity normal matrix.
            ps.last().set(p);
            model.renderToBuffer(ps, vertexConsumer, light, OverlayTexture.NO_OVERLAY, -1);
        });
    }

    /**
     * 26.2 dropped {@code HumanoidArmorLayer#setPartVisibility} because vanilla armour is now four separate baked
     * models (one per slot). The AC armours are still one model per set, so the 1.21.1 masking is reproduced.
     * Their extra boxes (hood/horns/gem/cape) hang off head and body, so they follow those parts' visibility.
     */
    @Unique
    private static void ac_setPartVisibility(HumanoidModel model, EquipmentSlot slot) {
        model.head.visible = false;
        model.hat.visible = false;
        model.body.visible = false;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
        model.rightLeg.visible = false;
        model.leftLeg.visible = false;
        switch (slot) {
            case HEAD -> {
                model.head.visible = true;
                model.hat.visible = true;
            }
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
            }
        }
    }

    /** The AC model for an armour item, or null if the item is not AC armour and vanilla should handle it. */
    @Unique
    @Nullable
    private static HumanoidModel ac_modelFor(Item item) {
        if (!(item instanceof PrimordialArmorItem || item instanceof HazmatArmorItem || item instanceof DivingArmorItem
                || item instanceof GingerbreadArmorItem || item instanceof DarknessArmorItem || item instanceof RainbounceBootsItem)) {
            return null;
        }
        ac_bakeModels();
        if (item instanceof PrimordialArmorItem) {
            return alexscaves$primordialArmorModel;
        }
        if (item instanceof HazmatArmorItem) {
            return alexscaves$hazmatArmorModel;
        }
        if (item instanceof DivingArmorItem) {
            return alexscaves$divingArmorModel;
        }
        if (item instanceof GingerbreadArmorItem) {
            return alexscaves$gingerbreadArmorModel;
        }
        if (item instanceof DarknessArmorItem) {
            return alexscaves$darknessArmorModel;
        }
        return alexscaves$rainbounceArmorModel;
    }

    /** Leggings take the {@code _1} sheet, every other slot {@code _0} — the 1.21.1 getArmorTexture convention. */
    @Unique
    private static Identifier ac_textureFor(Item item, EquipmentSlot slot) {
        boolean legs = slot == EquipmentSlot.LEGS;
        if (item instanceof PrimordialArmorItem) {
            return legs ? AC_PRIMORDIAL_LEGS : AC_PRIMORDIAL;
        }
        if (item instanceof HazmatArmorItem) {
            return legs ? AC_HAZMAT_LEGS : AC_HAZMAT;
        }
        if (item instanceof DivingArmorItem) {
            return legs ? AC_DIVING_LEGS : AC_DIVING;
        }
        return legs ? AC_GINGERBREAD_LEGS : AC_GINGERBREAD;
    }

    /** Re-bakes when the EntityModelSet is swapped out, i.e. across a resource reload. */
    @Unique
    private static void ac_bakeModels() {
        EntityModelSet models = Minecraft.getInstance().getEntityModels();
        if (alexscaves$bakedFrom != models) {
            alexscaves$darknessArmorModel = new DarknessArmorModel(models.bakeLayer(ACModelLayers.DARKNESS_ARMOR));
            alexscaves$rainbounceArmorModel = new RainbounceArmorModel(models.bakeLayer(ACModelLayers.RAINBOUNCE_ARMOR));
            alexscaves$primordialArmorModel = new PrimordialArmorModel(models.bakeLayer(ACModelLayers.PRIMORDIAL_ARMOR));
            alexscaves$hazmatArmorModel = new HazmatArmorModel(models.bakeLayer(ACModelLayers.HAZMAT_ARMOR));
            alexscaves$divingArmorModel = new DivingArmorModel(models.bakeLayer(ACModelLayers.DIVING_ARMOR));
            alexscaves$gingerbreadArmorModel = new GingerbreadArmorModel(models.bakeLayer(ACModelLayers.GINGERBREAD_ARMOR));
            alexscaves$bakedFrom = models;
        }
    }
}
