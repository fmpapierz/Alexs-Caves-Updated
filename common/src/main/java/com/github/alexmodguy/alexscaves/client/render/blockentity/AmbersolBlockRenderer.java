package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.server.block.blockentity.AmbersolBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 batched renderer.
 * <p>
 * The ambersol block has a NORMAL full-cube block model ({@code assets/alexscaves/models/block/ambersol.json},
 * {@code AmbersolBlock#getRenderShape() == RenderShape.MODEL}), so the unported stub did not leave an invisible
 * block -- it left a visible amber cube with no light rays. This renderer draws only the rays: a camera-facing
 * fan of {@code lights} long tapered triangles radiating from the block centre, bright cream at the centre
 * fading to transparent amber at the tips, slowly spinning and pulsing.
 * <p>
 * What changed beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit} split:
 * <ul>
 *   <li><b>The whole batching layer is gone.</b> Pre-26.2, {@code render()} only stuffed the block entity into a
 *       static {@code allOnScreen} map and a {@code RenderLevelStageEvent.AFTER_TRANSLUCENT_BLOCKS} handler
 *       ({@code ClientEvents#postRenderStage} at 1.20.1) drew every ambersol in one pass, sorted back-to-front
 *       by camera distance, because {@code ambersol_shine} writes depth and the additive quads would otherwise
 *       occlude each other. 26.2 does that sort for us and does it better: every
 *       {@code submitCustomGeometry} with the same RenderType is batched into ONE draw
 *       ({@code CustomFeatureRenderer.Submit#batchKey} is the render type, and
 *       {@code SimpleFeatureRenderPhase} groups by it), and because that type has {@code sortOnUpload}
 *       {@code RenderTypeFeatureRenderer.Group#getOrAddDraw} attaches the projection's
 *       {@code VertexSorting} -- so the frame's ambersol quads are sorted per QUAD, not merely per block.
 *       Hence no static map, no level-render hook, and {@code renderEntireBatch} is deleted (nothing in the
 *       26.2 tree called it; the surviving reference is the TODO in neoforge {@code ClientEvents} around
 *       line 75, which can drop Ambersol from its list).</li>
 *   <li>The {@code AlexsCaves.CLIENT_CONFIG.ambersolShines} gate lived on that removed event handler, so it
 *       moves here or the option would silently stop working.</li>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no partialTick, no camera entity -- so
 *       the shine scale, the animation clock, and the per-block random values are all read up front in
 *       {@code extractRenderState}.</li>
 * </ul>
 * The pre-26.2 {@code renderAt} also built a {@code RenderType.lines()} VertexConsumer it never wrote a single
 * vertex to (with a comment about needing a selection box behind transparent blocks); that was dead code in
 * 1.20.1 too and is not carried over.
 */
public class AmbersolBlockRenderer<T extends AmbersolBlockEntity> implements BlockEntityRenderer<T, AmbersolBlockRenderer.AmbersolRenderState> {

    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0D) / 2.0D);
    private static final int SHINE_R = 215;
    private static final int SHINE_G = 89;
    private static final int SHINE_B = 32;

    private static final int SHINE_CENTER_R = 255;
    private static final int SHINE_CENTER_G = 254;
    private static final int SHINE_CENTER_B = 233;

    /** Alpha of the shared origin vertex; the three outer vertices are alpha 0, as pre-26.2. */
    private static final int SHINE_CENTER_A = 230;

    public AmbersolBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public AmbersolRenderState createRenderState() {
        return new AmbersolRenderState();
    }

    @Override
    public void extractRenderState(T ambersol, AmbersolRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(ambersol, state, partialTicks, cameraPos, breakProgress);
        // Was checked by the caller of the deleted renderEntireBatch (ClientEvents, AFTER_TRANSLUCENT_BLOCKS).
        state.shines = AlexsCaves.CLIENT_CONFIG.ambersolShines.get();
        // Deliberately the camera ENTITY's feet position and tick count, not the `cameraPos` argument (which is
        // the eye position): that is what the pre-26.2 code fed calculateShineScale, and the null branch keeping
        // scale at 1.0F / time at 0.0F is its behaviour too. The difference is under 1% of the 200-block falloff,
        // but the tick count has to come from the entity anyway, so read both from the same place.
        Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
        if (cameraEntity != null) {
            state.shineScale = ambersol.calculateShineScale(cameraEntity.getPosition(partialTicks));
            state.time = cameraEntity.tickCount + partialTicks;
        } else {
            state.shineScale = 1.0F;
            state.time = 0.0F;
        }
        // Per-block constants seeded from the block position in AmbersolBlockEntity's constructor.
        state.lights = ambersol.getLights();
        state.rotSpeed = ambersol.getRotSpeed();
        state.rotOffset = ambersol.getRotOffset();
    }

    @Override
    public void submit(AmbersolRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // calculateShineScale is pow(sin(dist / 200 * PI), 0.5) * 3, so it is 0 when the camera is inside the
        // block and again past 200 blocks: standing on an ambersol legitimately shows no rays at all.
        if (!state.shines || state.shineScale <= 0.0F) {
            return;
        }
        // Copied into locals: submitCustomGeometry defers the lambda to draw time, so nothing in it may reach
        // back into the render state (which is pooled and re-extracted next frame).
        final float scale = state.shineScale;
        final int lights = state.lights;
        final float time1 = state.time * state.rotSpeed * 0.3F;
        final float time2 = state.time * 0.1F;

        poseStack.pushPose();
        // The submit pose is at the block's minimum corner (LevelRenderer#submitBlockEntities), while the
        // pre-26.2 batch translated to Vec3.atCenterOf(pos).
        poseStack.translate(0.5F, 0.5F, 0.5F);
        // Billboard. camera.orientation is the 26.2 render-state copy of EntityRenderDispatcher#cameraOrientation.
        poseStack.mulPose(camera.orientation);
        poseStack.mulPose(Axis.ZN.rotationDegrees(state.rotOffset));
        for (int i = 0; i < lights; i++) {
            final float length = (float) (3F + Math.sin(time2 + i * 2)) * scale;
            final float width = (float) (1F - 0.2F * Math.abs(Math.cos(time2 - i * Math.PI * 0.5F))) * scale;
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZN.rotationDegrees(time1 - (i / (float) lights * 360)));
            // One submit per ray because each ray needs its own pose and the lambda only receives one; they all
            // share a RenderType so the collector still merges them into a single sorted draw. The vertex order
            // is the original's origin / left / right / left -- a degenerate quad standing in for a triangle,
            // because ambersol_shine is a QUADS type (same trick as the vanilla lightning bolt and the ported
            // HologramProjectorBlockRenderer light cone).
            submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getAmbersolShine(), (pose, buffer) -> {
                // 4-argument setColor, not the ARGB single-int form: no alpha-fixup trap here.
                buffer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(SHINE_CENTER_R, SHINE_CENTER_G, SHINE_CENTER_B, SHINE_CENTER_A);
                buffer.addVertex(pose, -HALF_SQRT_3 * width, length, 0.0F).setColor(SHINE_R, SHINE_G, SHINE_B, 0);
                buffer.addVertex(pose, HALF_SQRT_3 * width, length, 0.0F).setColor(SHINE_R, SHINE_G, SHINE_B, 0);
                buffer.addVertex(pose, -HALF_SQRT_3 * width, length, 0.0F).setColor(SHINE_R, SHINE_G, SHINE_B, 0);
            });
            poseStack.popPose();
        }
        poseStack.popPose();
        // TODO(26.2-render): ACRenderTypes.getAmbersolShine() is still the stock RenderTypes.lightning()
        // stand-in. It matches the pre-26.2 ambersol_shine type on everything that shapes these quads --
        // POSITION_COLOR, QUADS, the lightning shader, cull on, no lightmap, depth write on, sortOnUpload -- and
        // BlendFunction.LIGHTNING (SRC_ALPHA, ONE) is exactly the colour blend of AC's EYES_ALPHA_TRANSPARENCY
        // shard. Two shards have no 26.2 equivalent yet: VIEW_OFFSET_Z_LAYERING (a 0.99975586 modelview scale
        // that nudged the quads towards the viewer to stop them z-fighting the amber cube they start inside) and
        // PARTICLES_TARGET (26.2's OutputTarget has no particles target; lightning() uses WEATHER_TARGET). Both
        // belong in ACRenderTypes, not here.
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box and its default is the block's unit cube, but the rays reach several blocks past it, so without
     * this the whole fan pops out the moment the ambersol cube itself leaves the frustum. Same box the pre-26.2
     * {@code AmbersolBlockEntity#getRenderBoundingBox} used (that method is now dead code -- 26.2 moved the hook
     * off BlockEntity onto the renderer -- see the note on HologramProjectorBlockEntity#getRenderBoundingBox).
     * Deliberately NOT annotated {@code @Override}: the method does not exist on Fabric, where this is simply an
     * unused method.
     */
    public AABB getRenderBoundingBox(T ambersol) {
        BlockPos pos = ambersol.getBlockPos();
        return new AABB(pos.getX() - 4, pos.getY() - 4, pos.getZ() - 4, pos.getX() + 5, pos.getY() + 5, pos.getZ() + 5);
    }

    /**
     * 256, as pre-26.2 (the default is 64). The shine peaks at 100 blocks out and only fades to nothing at 200,
     * so the rays have to keep being extracted far past normal block-entity range.
     */
    public int getViewDistance() {
        return 256;
    }

    public static class AmbersolRenderState extends BlockEntityRenderState {
        /** AlexsCaves.CLIENT_CONFIG.ambersolShines, read in extract because submit has no config-free moment. */
        public boolean shines = true;
        public float shineScale;
        /** Camera entity tickCount + partialTicks: the animation clock for both the spin and the pulse. */
        public float time;
        public int lights;
        public float rotSpeed;
        public float rotOffset;
    }
}
