package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.layered.ACModelLayers;
import com.github.alexmodguy.alexscaves.client.model.layered.DarknessArmorModel;
import com.github.alexmodguy.alexscaves.client.model.layered.RainbounceArmorModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.item.CustomArmorPostRender;
import com.github.alexmodguy.alexscaves.server.item.DarknessArmorItem;
import com.github.alexmodguy.alexscaves.server.item.RainbounceBootsItem;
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
 * Replaces vanilla's equipment-asset armour draw for the two AC armours that need a non-standard render type:
 * the darkness set (translucent body + emissive glow overlay) and the rainbounce boots (tesla-bulb type at full
 * bright). Both are tagged with {@link CustomArmorPostRender}; every other AC armour keeps the vanilla path.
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

    @Unique
    private static EntityModelSet alexscaves$bakedFrom;
    @Unique
    private static DarknessArmorModel alexscaves$darknessArmorModel;
    @Unique
    private static RainbounceArmorModel alexscaves$rainbounceArmorModel;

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
        if (!(itemStack.getItem() instanceof CustomArmorPostRender)) {
            return;
        }
        ci.cancel();
        Equippable equippable = itemStack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot() != equipmentSlot) {
            return;
        }
        boolean darkness = itemStack.getItem() instanceof DarknessArmorItem;
        boolean rainbounce = itemStack.getItem() instanceof RainbounceBootsItem;
        if (!darkness && !rainbounce) {
            return;
        }
        HumanoidModel model = darkness ? ac_darknessArmorModel() : ac_rainbounceArmorModel();
        // The entity is not on the render state in 26.2; DarknessArmorModel#withAnimations still needs it for the
        // cape/horn sway, so it comes off the AC duck EntityRendererExtractMixin fills in at extract time.
        LivingEntity wearer = ACEntityRenderHelper.source(state, LivingEntity.class);
        // submitCustomGeometry DEFERS: these models are shared statics, so posing them here would leave every
        // deferred draw on screen using the LAST wearer's pose. Pose inside the lambda instead.
        Runnable pose = () -> {
            model.setupAnim(state);
            if (wearer != null && model instanceof DarknessArmorModel darknessModel) {
                darknessModel.withAnimations(wearer);
            }
            ac_setPartVisibility(model, equipmentSlot);
        };
        boolean foil = itemStack.hasFoil();
        if (darkness) {
            ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.entityTranslucent(AC_DARKNESS_ARMOR), model, lightCoords, 1, pose);
            if (foil) {
                // 1.21.1 folded the glint into the base draw with VertexMultiConsumer(entityGlintDirect, …);
                // 26.2 has no multi-consumer on the submit pipeline, so it is a second ordered draw exactly as
                // vanilla's own EquipmentLayerRenderer does it. entityGlintDirect became armorEntityGlint.
                ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.armorEntityGlint(), model, lightCoords, 2, pose);
            }
            ac_submitArmor(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(AC_DARKNESS_ARMOR_GLOW), model, 240, 3, pose);
        } else {
            ac_submitArmor(submitNodeCollector, poseStack, ACRenderTypes.getTeslaBulb(AC_RAINBOUNCE_BOOTS), model, 240, 1, pose);
            if (foil) {
                ac_submitArmor(submitNodeCollector, poseStack, RenderTypes.armorEntityGlint(), model, 240, 2, pose);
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

    @Unique
    private static DarknessArmorModel ac_darknessArmorModel() {
        ac_bakeModels();
        return alexscaves$darknessArmorModel;
    }

    @Unique
    private static RainbounceArmorModel ac_rainbounceArmorModel() {
        ac_bakeModels();
        return alexscaves$rainbounceArmorModel;
    }

    /** Re-bakes when the EntityModelSet is swapped out, i.e. across a resource reload. */
    @Unique
    private static void ac_bakeModels() {
        EntityModelSet models = Minecraft.getInstance().getEntityModels();
        if (alexscaves$bakedFrom != models) {
            alexscaves$darknessArmorModel = new DarknessArmorModel(models.bakeLayer(ACModelLayers.DARKNESS_ARMOR));
            alexscaves$rainbounceArmorModel = new RainbounceArmorModel(models.bakeLayer(ACModelLayers.RAINBOUNCE_ARMOR));
            alexscaves$bakedFrom = models;
        }
    }
}
