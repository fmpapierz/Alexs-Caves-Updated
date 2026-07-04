package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BurrowingArrowModel;
import com.github.alexmodguy.alexscaves.server.entity.item.BurrowingArrowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class BurrowingArrowRenderer extends EntityRenderer<BurrowingArrowEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/burrowing_arrow.png");
    private static final BurrowingArrowModel MODEL = new BurrowingArrowModel();

    public BurrowingArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): submit the burrowing arrow model.
        // Was: rotate by yaw/pitch, translate, apply shake wobble, MODEL.setupAnim(entity, ...),
        // submit via RenderType.entityCutoutNoCull(TEXTURE). Move per-entity rotation/shake into a
        // custom render state + extractRenderState, then submit through submitNodeCollector.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

}
