package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.UnderzealotModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.entity.living.UnderzealotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

public class UnderzealotRenderer extends MobRenderer<UnderzealotEntity, UnderzealotRenderer.RenderState, UnderzealotModel> implements CustomBookEntityRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/underzealot.png");

    private boolean sepia = false;
    public UnderzealotRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new UnderzealotModel(), 0.25F);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(UnderzealotEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.buriedProgress = entity.getBuriedProgress(partialTicks);
    }

    /**
     * The pre-26.2 {@code render()} override, split across the two phases. {@code noBurrowing} is a plain field
     * on the shared model read by {@code UnderzealotModel#setupAnim}, which the submit pipeline only runs at
     * draw time, so it has to be set here rather than in {@code extractRenderState}. The buried-progress bail
     * is the original's {@code return} before {@code super.render}: a fully buried underzealot is invisible in
     * the world but still drawn in the cave book, where the burrow animation is suppressed outright.
     */
    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        this.model.noBurrowing = sepia;
        if (state.buriedProgress == 1.0F && !sepia) {
            return;
        }
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(RenderState state, boolean normal, boolean translucent, boolean outline) {
        return sepia ? ACRenderTypes.getBookWidget(TEXTURE, true) : super.getRenderType(state, normal, translucent, outline);
    }

    @Override
    public void setSepiaFlag(boolean sepiaFlag) {
        this.sepia = sepiaFlag;
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    public static class RenderState extends LivingEntityRenderState {
        /** UnderzealotEntity#getBuriedProgress(partialTick): 1.0F means fully underground. */
        public float buriedProgress;
    }
}
