package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.BoundroidModel;
import com.github.alexmodguy.alexscaves.client.model.QuarrySmasherModel;
import com.github.alexmodguy.alexscaves.server.entity.item.QuarrySmasherEntity;
import com.github.alexthe666.citadel.client.render.LightningBoltData;
import com.github.alexthe666.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QuarrySmasherRenderer extends EntityRenderer<QuarrySmasherEntity, EntityRenderState> {

    private static final QuarrySmasherModel QUARRY_SMASHER_MODEL = new QuarrySmasherModel();
    private static final BoundroidModel BOUNDROID_MODEL = new BoundroidModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/quarry_smasher.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/quarry_smasher_glow.png");
    private static final Identifier TEXTURE_BOUNDROID = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boundroid_quarry.png");
    private static final Identifier TEXTURE_CHAIN = Identifier.withDefaultNamespace("textures/block/chain.png");
    private static final Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();
    private static final LightningBoltData.BoltRenderInfo LIGHTNING_BOLT_INFO = new LightningBoltData.BoltRenderInfo(0.0F, 0.01F, 0.3F, 0.6F, new Vector4f(0.71F, 0.76F, 0.95F, 0.3F), 0);


    public QuarrySmasherRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    public boolean shouldRender(QuarrySmasherEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            for (PartEntity part : entity.getParts()) {
                if (camera.isVisible(part.getBoundingBoxForCulling())) {
                    return true;
                }
            }
            return entity.lastMiningArea != null && camera.isVisible(entity.lastMiningArea);
        }
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): re-implement quarry-smasher render via the submit pipeline. Old render() drew:
        //  - QUARRY_SMASHER_MODEL (cutout TEXTURE + glow eyes layer scaled by active progress),
        //  - lightning bolts (LightningRender) from the mining-area corners to the arms,
        //  - the BOUNDROID_MODEL head part and a hanging chain via BoundroidWinchRenderer.renderChain.
        //  Lightning bolt update logic depends on per-entity state and must move into extractRenderState/submit.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private LightningRender getLightingRender(UUID uuid) {
        if (lightningRenderMap.get(uuid) == null) {
            lightningRenderMap.put(uuid, new LightningRender());
        }
        return lightningRenderMap.get(uuid);
    }

    @Override
    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }
}
