package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.DarkArrowModel;
import com.github.alexmodguy.alexscaves.server.entity.item.DarkArrowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class DarkArrowRenderer extends EntityRenderer<DarkArrowEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/dark_arrow.png");
    private static final DarkArrowModel MODEL = new DarkArrowModel();

    public DarkArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): submit the dark arrow model.
        // Was: rotate by yaw/pitch, translate, shake wobble, fade alpha (entity.getFadeOut / getArrowRed),
        // MODEL.setupAnim(entity, ...), submit via RenderType.entityTranslucent(TEXTURE) at light 240 with packed color.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

}
