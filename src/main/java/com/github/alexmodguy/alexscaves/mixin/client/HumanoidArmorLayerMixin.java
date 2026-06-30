package com.github.alexmodguy.alexscaves.mixin.client;


import com.github.alexmodguy.alexscaves.server.item.CustomArmorPostRender;
import com.google.common.collect.Maps;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin extends RenderLayer {

    private static final Map<String, Identifier> AC_ARMOR_LOCATION_CACHE = Maps.newHashMap();
    private ItemStack lastArmorItemStackRendered = ItemStack.EMPTY;

    public HumanoidArmorLayerMixin(RenderLayerParent renderLayerParent) {
        super(renderLayerParent);
    }

    // 26.2: renderArmorPiece was rewritten to the render-state pipeline:
    //   renderArmorPiece(PoseStack, SubmitNodeCollector, ItemStack, EquipmentSlot, int lightCoords, S state)V
    // The previous 12-arg (PoseStack, MultiBufferSource, LivingEntity, EquipmentSlot, int, HumanoidModel, 6 floats)
    // signature, ArmorItem, ArmorItem#getMaterial()/ArmorMaterial#layers(), MultiBufferSource and the old
    // ClientHooks.getArmorModel/getArmorTexture overloads were all REMOVED.
    @Inject(
            method = {"Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"},
            at = @At(value = "HEAD"),
            remap = true,
            cancellable = true
    )
    private void ac_renderArmorPiece(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, ItemStack itemStack, EquipmentSlot equipmentSlot, int lightCoords, HumanoidRenderState state, CallbackInfo ci) {
        if (itemStack.getItem() instanceof CustomArmorPostRender) {
            ci.cancel();
            lastArmorItemStackRendered = itemStack;
            // TODO(26.2-render): custom armor rendering must be re-implemented against the 26.2
            // render-state + SubmitNodeCollector pipeline. ArmorItem and the ArmorMaterial.Layer
            // texture lookup no longer exist; armor data lives on the EQUIPPABLE data component and
            // the engine resolves equipment assets via EquipmentClientInfo / EquipmentAssetManager.
            // Original 1.21 logic preserved below for recovery:
            //
            // ItemStack itemstack = livingEntity.getItemBySlot(equipmentSlot);
            // Item item = itemstack.getItem();
            // if (item instanceof ArmorItem armorItem && armorItem.getEquipmentSlot() == equipmentSlot) {
            //     boolean legs = equipmentSlot == EquipmentSlot.LEGS;
            //     HumanoidModel model = this.getParentModel() instanceof HumanoidModel hm ? hm : humanoidModel;
            //     Model armorModel = ClientHooks.getArmorModel(livingEntity, itemstack, equipmentSlot, model);
            //     setPartVisibility((HumanoidModel) armorModel, equipmentSlot);
            //     Identifier texture = getACArmorResource(livingEntity, itemstack, equipmentSlot, null);
            //     ACArmorRenderProperties.renderCustomArmor(poseStack, multiBufferSource, light,
            //         lastArmorItemStackRendered, armorItem, armorModel, legs, texture);
            // }
        }
    }

    // TODO(26.2-render): getACArmorResource depended on ArmorItem#getMaterial() and
    // ArmorMaterial#layers() (moved to net.minecraft.world.item.equipment and reshaped) plus the
    // removed ClientHooks.getArmorTexture(entity, stack, Layer, innerModel, slot) overload. Texture
    // resolution must be rebuilt from the EQUIPPABLE component's asset id via EquipmentClientInfo.
    // Original implementation retained in VCS history.
}
