package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.model.LicowitchModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.LicowitchEntity;
import com.github.alexmodguy.alexscaves.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class LicowitchRenderer extends MobRenderer<LicowitchEntity, LivingEntityRenderState, LicowitchModel> {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/licowitch.png");

    private static final Set<LicowitchEntity> allTeleportingLicowitchOnScreen = new HashSet<>();

    private static final LicowitchModel TELEPORTING_MODEL = new LicowitchModel();

    public LicowitchRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new LicowitchModel(), 0.5F);
        // TODO(26.2-render): ItemInHandLayer now requires S extends ArmedEntityRenderState and M implements ArmedModel<S>.
        // The old ItemLayer (custom renderArmWithItem for the sugar staff / crossed arms) needs the armed render-state. Re-add then.
        this.addLayer(new TeleportingDoubleLayer());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    public static void renderEntireBatch(LevelRenderer levelRenderer, PoseStack posestack, int renderTick, Camera camera, float partialTick) {
        // TODO(26.2-render): re-implement the batched teleporting-double pass under the submit pipeline.
        // The old code drove TELEPORTING_MODEL.setupAnim(entity,...) + renderToBuffer per licowitch using the purple-witch shader;
        // renderToBuffer/per-entity model setupAnim are gone in 26.2. Needs a SubmitNodeCollector and a per-entity render state.
        allTeleportingLicowitchOnScreen.clear();
    }

    // TODO(26.2-render): old render() override tracked teleporting licowitch into allTeleportingLicowitchOnScreen
    // (entity.getTeleportingToPos() != null). Re-wire via extractRenderState / a custom render state in the runtime pass.

    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
        //witches in vanilla are scaled down for some reason
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    public boolean shouldRender(LicowitchEntity entity, net.minecraft.client.renderer.culling.Frustum camera, double x, double y, double z) {
        return super.shouldRender(entity, camera, x, y, z) || entity.getTeleportingToPos() != null;
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    protected void setupRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
    }

    class TeleportingDoubleLayer extends RenderLayer<LivingEntityRenderState, LicowitchModel> {

        public TeleportingDoubleLayer() {
            super(LicowitchRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): teleporting double previously used entity.getTeleportingProgress / getTeleportingToPos and the
            // purple-witch shader; needs a custom render state to carry progress. Submit the parent model twice (texture + shader) then.
            float progress = 0.0F;
            if (progress > 0.0F) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.PURPLE_WITCH_SHADER);
                submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, RenderTypes.entityTranslucentCullItemTarget(LicowitchRenderer.this.getTextureLocation(state)), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), ColorUtil.packColor(1.0F, 1.0F - progress, 1.0F, progress), null, state.outlineColor, null);
                submitNodeCollector.submitModel(this.getParentModel(), state, poseStack, ACRenderTypes.getPurpleWitch(LicowitchRenderer.this.getTextureLocation(state)), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), ColorUtil.packColor(1.0F, 0.0F, 1.0F, progress), null, state.outlineColor, null);
            }
        }
    }
}
