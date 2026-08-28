package com.github.alexmodguy.alexscaves.client.event;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource;
import com.github.alexmodguy.alexscaves.client.render.item.RaygunRenderHelper;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The two level-space draws AC adds on top of vanilla's own: the raygun beams (third person from the
 * shooter, first person from the camera) and the shadow ribbon dragged behind an entity under Darkness
 * Incarnate.
 *
 * <p>Both used to be NeoForge event handlers — {@code RenderLivingEvent.Post} and
 * {@code RenderLevelStageEvent} — and both now run from AC's own mixins in {@code :common}
 * ({@code LivingEntityRendererSubmitMixin}, {@code LevelRendererFirstPersonRaysMixin}), so the two loaders
 * share one path.</p>
 */
public final class ACWorldRenderHandler {

    private static final Identifier TRAIL_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/particle/teletor_trail.png");

    private ACWorldRenderHandler() {
    }

    /**
     * Runs at the tail of every living entity's submit — the moment NeoForge fires {@code RenderLivingEvent.Post}
     * at, with the renderer's own transform already popped, so the pose stack sits at the entity's interpolated
     * position.
     */
    public static void postRenderLiving(LivingEntityRenderState renderState, PoseStack poseStack,
                                        SubmitNodeCollector submitNodeCollector) {
        // The source entity is stashed on every LivingEntityRenderState by LivingEntityRendererExtractMixin;
        // the render state itself carries none of what these draws read.
        ACRenderStateSource source = (ACRenderStateSource) renderState;
        LivingEntity entity = source.ac_getSourceEntity();
        if (entity == null) {
            return;
        }
        float partialTick = source.ac_getSourcePartialTick();
        // Raygun beams drawn from the shooter's own model. Only the camera entity in first person is skipped --
        // submitFirstPersonRaygunRays draws that one from the camera instead, and drawing it here as well would
        // double it. The pre-26.2 handler tested the camera type alone, which also silenced every OTHER entity's
        // beams for as long as the player stayed in first person.
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.options.getCameraType().isFirstPerson() && entity == minecraft.getCameraEntity())) {
            RaygunRenderHelper.renderRaysFor(entity, entity.getPosition(partialTick), poseStack,
                    submitNodeCollector, partialTick, false, 0);
        }
        if (entity.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE) && entity.isAlive()) {
            submitDarknessTrail(entity, renderState, poseStack, submitNodeCollector, partialTick);
        }
    }

    /**
     * The first-person raygun beams, drawn from the camera rather than from the shooter's model. This is level
     * geometry, not hand geometry: the beam reaches all the way to its impact point, so it belongs in the level
     * pass's projection.
     *
     * <p>Pass 2 (the irradiated glow) is submitted before pass 1 (the beam), the order the 1.21.1 AFTER_SKY and
     * AFTER_ENTITIES render stages drew them in. Nothing depends on that order any more: the glow pass draws
     * into AC's own irradiated target and only reaches the screen through that chain's composite, so the two
     * never share a pixel to sort against.</p>
     *
     * @param cameraPos the camera's world position, which the caller's identity pose stack is relative to
     */
    public static void submitFirstPersonRaygunRays(Vec3 cameraPos, SubmitNodeCollector submitNodeCollector,
                                                   float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.options.getCameraType().isFirstPerson()
                || !(minecraft.getCameraEntity() instanceof LivingEntity living)) {
            return;
        }
        PoseStack poseStack = new PoseStack();
        RaygunRenderHelper.renderRaysFor(living, cameraPos, poseStack, submitNodeCollector, partialTick, true, 2);
        RaygunRenderHelper.renderRaysFor(living, cameraPos, poseStack, submitNodeCollector, partialTick, true, 1);
    }

    /**
     * The ribbon of shadow dragged behind an entity under Darkness Incarnate: a strip of quads through the
     * entity's last 60 recorded positions. The ring buffer behind it is filled by
     * {@link ACClientEventHooks#onEntityTickPost}, and this is its only reader.
     *
     * <p>The samples are all resolved before the submit: {@code submitCustomGeometry} defers its draw, so
     * nothing inside the callback may read state that can move between submit and draw.</p>
     */
    private static void submitDarknessTrail(LivingEntity entity, LivingEntityRenderState renderState,
                                            PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                            float partialTick) {
        final int sampleSize = 60;
        Vec3 trailOffset = new Vec3(0, entity.getBbHeight() * 0.5F, 0);
        Vec3 origin = entity.getPosition(partialTick);
        // points[0] is the entity itself; points[n+1] is trail sample n, in entity-local space.
        Vec3[] points = new Vec3[sampleSize + 1];
        points[0] = trailOffset;
        for (int i = 0; i < sampleSize; i++) {
            points[i + 1] = AlexsCaves.PROXY.getDarknessTrailPosFor(entity, i + 5, partialTick)
                    .subtract(origin).add(trailOffset);
        }
        float trailHeight = entity.getBbHeight() * 0.8F;
        Vec3 topAngleVec = new Vec3(0, trailHeight, 0);
        Vec3 bottomAngleVec = new Vec3(0, -trailHeight, 0);
        float trailA = DarknessIncarnateEffect.getIntensity(entity, partialTick, 20F);
        int packedLightIn = renderState.lightCoords;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TRAIL_TEXTURE),
                (pose, vertexconsumer) -> {
                    Matrix4f matrix4f = pose.pose();
                    for (int samples = 0; samples < sampleSize; samples++) {
                        Vec3 draw1 = points[samples];
                        Vec3 draw2 = points[samples + 1];
                        float u1 = samples / (float) sampleSize;
                        float u2 = u1 + 1 / (float) sampleSize;
                        vertexconsumer.addVertex(matrix4f, (float) (draw1.x + bottomAngleVec.x),
                                        (float) (draw1.y + bottomAngleVec.y), (float) (draw1.z + bottomAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u1, 1F).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                        vertexconsumer.addVertex(matrix4f, (float) (draw2.x + bottomAngleVec.x),
                                        (float) (draw2.y + bottomAngleVec.y), (float) (draw2.z + bottomAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u2, 1F).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                        vertexconsumer.addVertex(matrix4f, (float) (draw2.x + topAngleVec.x),
                                        (float) (draw2.y + topAngleVec.y), (float) (draw2.z + topAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u2, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                        vertexconsumer.addVertex(matrix4f, (float) (draw1.x + topAngleVec.x),
                                        (float) (draw1.y + topAngleVec.y), (float) (draw1.z + topAngleVec.z))
                                .setColor(0.0F, 0.0F, 0.0F, trailA).setUv(u1, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(packedLightIn).setNormal(0.0F, 1.0F, 0.0F);
                    }
                });
    }
}
