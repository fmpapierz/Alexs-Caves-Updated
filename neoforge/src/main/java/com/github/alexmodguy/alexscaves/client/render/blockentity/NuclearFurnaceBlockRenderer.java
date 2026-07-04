package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.NuclearFurnaceModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.blockentity.NuclearFurnaceBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class NuclearFurnaceBlockRenderer<T extends NuclearFurnaceBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    private static final NuclearFurnaceModel MODEL = new NuclearFurnaceModel();
    private static final Identifier OFF_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_off.png");
    private static final Identifier ON_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_on.png");
    private static final Identifier SUBCRITICAL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_subcritical.png");
    private static final Identifier CRITICAL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_critical.png");
    private static final Identifier SUPERCRITICAL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_supercritical.png");

    private static final Identifier OFF_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_off_glow.png");
    private static final Identifier ON_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_on_glow.png");
    private static final Identifier SUBCRITICAL_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_subcritical_glow.png");
    private static final Identifier CRITICAL_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_critical_glow.png");
    private static final Identifier SUPERCRITICAL_TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/nuclear_furnace/nuclear_furnace_supercritical_glow.png");

    public NuclearFurnaceBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying facing,
        // criticality, age, wasteScale, isUndergoingFission. Previous logic: rotZ(180), translate(0,-1.5,0),
        // MODEL.setupAnim(null, facing.toYRot()-180, criticality, age, wasteScale, 0), then submit MODEL twice via
        // submitNodeCollector.submitModel using getRenderTypeFor(false) then getRenderTypeFor(true) (light 240).
    }

    // TODO(26.2-render): criticality/fission are entity-derived; recompute from a custom render state once added.
    private RenderType getRenderTypeFor(int criticality, boolean undergoingFission, boolean glow) {
        if (!undergoingFission && criticality <= 0) {
            return glow ? ACRenderTypes.getEyesAlphaEnabled(OFF_TEXTURE_GLOW) : RenderTypes.entityCutout(OFF_TEXTURE);
        } else {
            if (criticality == 1) {
                return glow ? ACRenderTypes.getEyesAlphaEnabled(SUBCRITICAL_TEXTURE_GLOW) : RenderTypes.entityCutout(SUBCRITICAL_TEXTURE);
            } else if (criticality == 2) {
                return glow ? ACRenderTypes.getEyesAlphaEnabled(CRITICAL_TEXTURE_GLOW) : RenderTypes.entityCutout(CRITICAL_TEXTURE);
            } else if (criticality >= 3) {
                return glow ? ACRenderTypes.getEyesAlphaEnabled(SUPERCRITICAL_TEXTURE_GLOW) : RenderTypes.entityCutout(SUPERCRITICAL_TEXTURE);
            }
            return glow ? ACRenderTypes.getEyesAlphaEnabled(ON_TEXTURE_GLOW) : RenderTypes.entityCutout(ON_TEXTURE);
        }
    }
}
