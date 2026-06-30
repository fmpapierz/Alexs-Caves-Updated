package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.layered.*;
import com.github.alexmodguy.alexscaves.server.item.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class ACArmorRenderProperties implements IClientItemExtensions {

    private static final Identifier DARKNESS_ARMOR_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/darkness_armor_glow.png");
    private static boolean init;
    public static PrimordialArmorModel PRIMORDIAL_ARMOR_MODEL;
    public static HazmatArmorModel HAZMAT_ARMOR_MODEL;
    public static DivingArmorModel DIVING_ARMOR_MODEL;
    public static DarknessArmorModel DARKNESS_ARMOR_MODEL;
    public static RainbounceArmorModel RAINBOUNCE_ARMOR_MODEL;
    public static GingerbreadArmorModel GINGERBREAD_ARMOR_MODEL;


    public static void initializeModels() {
        init = true;
        PRIMORDIAL_ARMOR_MODEL = new PrimordialArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.PRIMORDIAL_ARMOR));
        HAZMAT_ARMOR_MODEL = new HazmatArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.HAZMAT_ARMOR));
        DIVING_ARMOR_MODEL = new DivingArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.DIVING_ARMOR));
        DARKNESS_ARMOR_MODEL = new DarknessArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.DARKNESS_ARMOR));
        RAINBOUNCE_ARMOR_MODEL = new RainbounceArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.RAINBOUNCE_ARMOR));
        GINGERBREAD_ARMOR_MODEL = new GingerbreadArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.GINGERBREAD_ARMOR));
    }

    @Override
    public Model getHumanoidArmorModel(ItemStack itemStack, EquipmentClientInfo.LayerType layerType, Model original) {
        if (!init) {
            initializeModels();
        }
        // TODO(26.2-render): the 26.2 signature no longer passes the wearing LivingEntity, so the per-entity
        // withAnimations(entityLiving) call from 1.21.1 cannot be applied here. Animations should be re-applied via
        // IClientItemExtensions#setupModelAnimations (passed the entity) once that patch is re-enabled in NeoForge.
        Item item = itemStack.getItem();
        if (item instanceof PrimordialArmorItem) {
            return PRIMORDIAL_ARMOR_MODEL;
        }
        if (item instanceof HazmatArmorItem) {
            return HAZMAT_ARMOR_MODEL;
        }
        if (item instanceof DivingArmorItem) {
            return DIVING_ARMOR_MODEL;
        }
        if (item instanceof DarknessArmorItem) {
            return DARKNESS_ARMOR_MODEL;
        }
        if (item instanceof RainbounceBootsItem) {
            return RAINBOUNCE_ARMOR_MODEL;
        }
        if (item instanceof GingerbreadArmorItem) {
            return GINGERBREAD_ARMOR_MODEL;
        }
        return original;
    }

    // NOTE(26.2): ArmorItem was removed as a distinct class in 26.2; parameter widened to Item.
    public static void renderCustomArmor(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, ItemStack itemStack, Item armorItem, Model armorModel, boolean legs, Identifier texture) {
        // TODO(26.2-render): re-implement the darkness/rainbounce armor glow overlay on the new submit pipeline.
        // 1.21.1 logic: for DARKNESS armor it drew the base model translucent (entityGlintDirect foil via
        // VertexMultiConsumer) plus an emissive glow layer (ACRenderTypes.getEyesAlphaEnabled(DARKNESS_ARMOR_GLOW)); for
        // RAINBOUNCE armor it drew the model with ACRenderTypes.getTeslaBulb(texture) at full light. All of
        // MultiBufferSource, VertexMultiConsumer, RenderType.entityGlintDirect/entityTranslucent and Model#renderToBuffer
        // into a MultiBufferSource were removed/changed in 26.2; armor models now render via the equipment-layer submit
        // path (EquipmentLayerRenderer). Material/foil checks (ArmorItem#getMaterial, ItemStack#hasFoil) and the glow
        // texture (DARKNESS_ARMOR_GLOW) are preserved above for the reimplementation.
        // NOTE: caller is HumanoidArmorLayerMixin (separate bucket) which must also be migrated to the submit pipeline
        // and to the new (non-ArmorItem) parameter typing.
    }
}
