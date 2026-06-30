package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.google.gson.annotations.Expose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.registries.BuiltInRegistries;

public class ItemWidget extends BookWidget {

    @Expose
    private String item;
    @Expose
    private String nbt;
    @Expose
    private boolean sepia;

    @Expose(serialize = false, deserialize = false)
    private ItemStack actualItem = ItemStack.EMPTY;

    public ItemWidget(int displayPage, String item, String nbt, boolean sepia, int x, int y, float scale) {
        super(displayPage, Type.ITEM, x, y, scale);
        this.item = item;
        this.nbt = nbt;
        this.sepia = sepia;
    }

    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (actualItem == null && item != null) {
            actualItem = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)));
            if (nbt != null && !nbt.isEmpty()) {
                CompoundTag parsedTag = null;
                try {
                    parsedTag = TagParser.parseCompoundFully(nbt);
                } catch (CommandSyntaxException e) {
                    e.printStackTrace();
                }
                if (parsedTag != null) {
                    final CompoundTag finalTag = parsedTag;
                    CustomData.update(DataComponents.CUSTOM_DATA, actualItem, existingTag -> {
                        existingTag.merge(finalTag);
                    });
                }
            }
        }
        float scale = 16.0F * getScale();

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), 0);
        poseStack.translate(0, 0, 50);
        renderItem(actualItem, poseStack, submitNodeCollector, sepia, scale);
        poseStack.popPose();

    }

    // TODO(26.2-render): item-in-GUI rendering completely rewritten in 26.2. Minecraft#getItemRenderer(), ItemRenderer,
    // BakedModel#getModel/getQuads/getRenderTypes/isCustomRenderer, ModelData, MultiBufferSource and VertexConsumer#putBulkData
    // are all removed. Items now render via ItemModelResolver -> ItemStackRenderState submitted through SubmitNodeCollector
    // (Minecraft#getItemModelResolver()). Reimplement: resolve the stack's render state for ItemDisplayContext.GUI, apply the
    // book transform (flip 180 for non-sepia; mirror + sepiaFlag on ACItemstackRenderer for sepia), and submit it. The old
    // sepia bypass (renderSepiaItem/renderModel/renderQuadList that re-emitted quads on the sepia book RenderType) is removed
    // here for COMPILE-FIRST; full logic preserved in git history.
    public static void renderItem(ItemStack itemStack, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, boolean sepia, float scale){
        // TODO(26.2-render): stubbed; see method note.
    }
}
