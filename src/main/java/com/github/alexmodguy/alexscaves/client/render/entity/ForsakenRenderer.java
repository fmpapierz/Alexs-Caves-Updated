package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ForsakenModel;
import com.github.alexmodguy.alexscaves.client.render.entity.layer.ForsakenHeldMobLayer;
import com.github.alexmodguy.alexscaves.server.entity.living.ForsakenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;

public class ForsakenRenderer extends MobRenderer<ForsakenEntity, LivingEntityRenderState, ForsakenModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/forsaken.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/forsaken_eyes.png");

    private static final Identifier TEXTURE_DARKNESS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/forsaken_darkness.png");

    private static final HashMap<Integer, Vec3> mouthParticlePositions = new HashMap<>();

    public ForsakenRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new ForsakenModel(), 1.15F);
        this.addLayer(new LayerGlow());
        this.addLayer(new ForsakenHeldMobLayer(this));
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    public static void renderEntireBatch(LevelRenderer levelRenderer, PoseStack poseStack, int renderTick, Camera camera, float partialTick) {
        mouthParticlePositions.clear();
    }

    @Override
    public void extractRenderState(ForsakenEntity entity, LivingEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // TODO(26.2-render): the mouth position depends on the animated model; capturing it here
        // (before setupAnim runs) is approximate. Old render() did:
        //   mouthParticlePositions.put(entity.getId(), this.model.getMouthPosition(Vec3.ZERO));
        mouthParticlePositions.put(entity.getId(), this.model.getMouthPosition(Vec3.ZERO));
    }

    public static Vec3 getMouthPositionFor(int entityId) {
        return mouthParticlePositions.get(entityId);
    }

    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, ForsakenModel> {

        public LayerGlow() {
            super(ForsakenRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            // TODO(26.2-render): draw the darkness overlay (RenderType.entityTranslucent(TEXTURE_DARKNESS),
            // alpha = entity.getDarknessAmount(partialTick)) and the eyes glow (RenderType.eyes(TEXTURE_EYES))
            // via the submit pipeline. The darkness alpha needs per-entity data on a custom render state.
        }
    }
}
