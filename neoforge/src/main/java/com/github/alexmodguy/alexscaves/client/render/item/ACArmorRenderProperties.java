package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.layered.*;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.item.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
        // The 26.2 signature no longer carries the wearer, so the per-entity withAnimations(...) call the
        // 1.21.1 version chained here has moved to setupModelAnimations below.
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

    /**
     * The cape/horn/hose idle sway that 1.21.1 applied by chaining {@code withAnimations(wearer)} onto the model
     * returned from {@link #getHumanoidArmorModel}. This is the hook NeoForge added for exactly that, and it is
     * where the call belongs — the model instances are shared statics, so posing them has to happen per wearer,
     * per frame, immediately before the draw.
     *
     * <p>NOTE(26.2-render): NeoForge does not call this yet. {@code IClientItemExtensions#setupModelAnimations}
     * still carries their own {@code "TODO 1.21.2: add back patch that calls this method from HumanoidArmorLayer"},
     * and nothing in the NeoForge tree invokes it. Until that patch returns, primordial/hazmat/darkness armour
     * renders in its bind pose. The models themselves are unchanged and correct; only the call site is missing.
     * If it stays missing, the same three calls can be made from AC's own {@code HumanoidArmorLayerMixin}
     * (:common) once that mixin is migrated to the submit pipeline.</p>
     */
    @Override
    public void setupModelAnimations(LivingEntity livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot,
                                     Model model, float limbSwing, float limbSwingAmount, float partialTick,
                                     float ageInTicks, float netHeadYaw, float headPitch) {
        if (livingEntity == null) {
            return;
        }
        if (model instanceof PrimordialArmorModel primordial) {
            primordial.withAnimations(livingEntity);
        } else if (model instanceof HazmatArmorModel hazmat) {
            hazmat.withAnimations(livingEntity);
        } else if (model instanceof DarknessArmorModel darkness) {
            darkness.withAnimations(livingEntity);
        }
    }

    /**
     * The two armour sets that draw themselves rather than going through the ordinary equipment layer: darkness
     * armour (translucent body plus an emissive glow overlay) and the rainbounce boots (drawn with the tesla-bulb
     * type at full block light).
     *
     * <p>26.2 notes. The material identity test the 1.21.1 version used ({@code armorItem.getMaterial() ==
     * ACItemRegistry.DARKNESS_ARMOR_MATERIAL.getHolder()}) is gone with {@code ArmorItem}; the item classes are an
     * exact stand-in, since those two materials are only ever worn by {@code DarknessArmorItem} and
     * {@code RainbounceBootsItem}. The foil was drawn in the same pass through
     * {@code VertexMultiConsumer.create(entityGlintDirect, base)}; {@code VertexMultiConsumer} is gone and vanilla
     * now submits the glint as its own ordered draw right behind the base — see {@code EquipmentLayerRenderer},
     * which this mirrors, including {@code RenderTypes.armorEntityGlint()} in place of {@code entityGlintDirect}.
     * The {@code 240} light values are the originals, not a full-bright stand-in.</p>
     *
     * <p>NOTE(26.2-render): nothing calls this yet. Its only caller is {@code HumanoidArmorLayerMixin} in
     * {@code :common}, which is still stubbed (its own bucket) because the texture lookup it fed in came from
     * {@code ArmorItem#getMaterial()}/{@code ArmorMaterial#layers()} and has to be rebuilt from the EQUIPPABLE
     * component via {@code EquipmentClientInfo}. When that lands it should call this with the layer's own
     * {@code HumanoidRenderState} — {@code submitModel} defers and runs {@code model.setupAnim(state)} at draw
     * time, so a state of the model's own type is required, which is why the signature gained one.</p>
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void renderCustomArmor(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light,
                                         ItemStack itemStack, Item armorItem, Model armorModel,
                                         HumanoidRenderState state, boolean legs, Identifier texture) {
        int outline = state.outlineColor;
        if (armorItem instanceof DarknessArmorItem) {
            submitNodeCollector.order(1).submitModel((Model) armorModel, state, poseStack,
                    RenderTypes.entityTranslucent(texture), light, OverlayTexture.NO_OVERLAY, -1, null, outline, null);
            if (itemStack.hasFoil()) {
                submitNodeCollector.order(2).submitModel((Model) armorModel, state, poseStack,
                        RenderTypes.armorEntityGlint(), light, OverlayTexture.NO_OVERLAY, -1, null, outline, null);
            }
            submitNodeCollector.order(3).submitModel((Model) armorModel, state, poseStack,
                    ACRenderTypes.getEyesAlphaEnabled(DARKNESS_ARMOR_GLOW), 240, OverlayTexture.NO_OVERLAY, -1, null,
                    outline, null);
        } else if (armorItem instanceof RainbounceBootsItem) {
            submitNodeCollector.order(1).submitModel((Model) armorModel, state, poseStack,
                    ACRenderTypes.getTeslaBulb(texture), 240, OverlayTexture.NO_OVERLAY, -1, null, outline, null);
            if (itemStack.hasFoil()) {
                submitNodeCollector.order(2).submitModel((Model) armorModel, state, poseStack,
                        RenderTypes.armorEntityGlint(), 240, OverlayTexture.NO_OVERLAY, -1, null, outline, null);
            }
        }
    }
}
