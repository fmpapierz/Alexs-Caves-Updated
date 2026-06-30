package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ConversionCrucibleModel;
import com.github.alexmodguy.alexscaves.server.block.blockentity.ConversionCrucibleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

public class ConversionCrucibleBlockRenderer<T extends ConversionCrucibleBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final ConversionCrucibleModel MODEL = new ConversionCrucibleModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/conversion_crucible.png");
    private static final Identifier TEXTURE_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/conversion_crucible_active.png");
    private static final Identifier TEXTURE_FLUID = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/conversion_crucible_fluid.png");
    private static final Identifier TEXTURE_HEX = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sugar_staff_hex.png");

    protected final RandomSource random = RandomSource.create();

    public ConversionCrucibleBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying
        // conversionProgress, splashProgress, itemDisplayProgress, age, displayItem, convertingToColor, filledLevel,
        // displayText. Previous logic submitted the crucible MODEL (RenderTypes.entityCutout(TEXTURE)), an animated
        // sauce/beam (ACRenderTypes.getVoidBeingCloud over FLUID/OVERLAY), stacked rotating hex quads
        // (SugarStaffHexRenderer.renderHex over TEXTURE_HEX), the converting item model (ACRenderTypes.getTeslaBulb,
        // formerly via ItemRenderer/ModelBlockRenderer.renderModel + BakedQuad putBulkData), an 8x-outline display
        // label (Font#drawInBatch8xOutline -> now submitNodeCollector.submitText), and an item beam cone
        // (ACRenderTypes.getCrucibleItemBeam). All of MultiBufferSource/VertexConsumer/BakedModel.getQuads were
        // removed in 26.2; reauthor via SubmitNodeCollector (submitModel/submitItem/submitText/submitCustomGeometry).
    }

    public int getViewDistance() {
        return 128;
    }
}
