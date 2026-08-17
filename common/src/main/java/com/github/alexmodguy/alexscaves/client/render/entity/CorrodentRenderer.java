package com.github.alexmodguy.alexscaves.client.render.entity;

import net.minecraft.world.phys.AABB;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CorrodentModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.CorrodentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CorrodentRenderer extends MobRenderer<CorrodentEntity, LivingEntityRenderState, CorrodentModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/corrodent.png");
    private static final Identifier TEXTURE_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/corrodent_eyes.png");
    private static final Map<BlockPos, Integer> allDugBlocksOnScreen = new HashMap<>();

    public CorrodentRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new CorrodentModel(), 0.5F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public void extractRenderState(CorrodentEntity entityIn, LivingEntityRenderState state, float partialTicks) {
        super.extractRenderState(entityIn, state, partialTicks);
        double x = Mth.lerp(partialTicks, entityIn.xOld, entityIn.getX());
        double y = Mth.lerp(partialTicks, entityIn.yOld, entityIn.getY());
        double z = Mth.lerp(partialTicks, entityIn.zOld, entityIn.getZ());
        float digAmount = entityIn.getDigAmount(partialTicks);
        if (digAmount > 0) {
            double digEffectDistance = 3;
            for (BlockPos mutableBlockPos : BlockPos.betweenClosed((int) Math.floor(x - digEffectDistance), (int) Math.floor(y - digEffectDistance), (int) Math.floor(z - digEffectDistance), (int) Math.floor(x + digEffectDistance), (int) Math.floor(y + digEffectDistance), (int) Math.floor(z + digEffectDistance))) {
                int amount = (int) (entityIn.getCorrosionAmount(mutableBlockPos) * digAmount);
                if (amount >= 0) {
                    allDugBlocksOnScreen.put(mutableBlockPos.immutable(), Math.max(allDugBlocksOnScreen.getOrDefault(mutableBlockPos, -1), amount));
                }
            }
        }
    }

    @Override
    public void submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitDugBlockOverlays(submitNodeCollector, camera);
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    /**
     * The corrosion crumbling overlay, which pre-26.2 was a separate whole-level pass: {@code render()} only
     * filled {@link #allDugBlocksOnScreen}, and a {@code RenderLevelStageEvent} handler in ClientEvents drew
     * every collected block through {@code renderBuffers().crumblingBufferSource()} +
     * {@code BlockRenderDispatcher.renderBreakingTexture} and then {@code endBatch()}ed it. All three of those
     * are gone in 26.2, but their replacement is reachable from right here:
     * {@code SubmitNodeCollector#submitBreakingBlockModel} feeds the same {@code ModelBakery.DESTROY_TYPES}
     * geometry into the engine's own breaking-overlay phase (the SheetedDecalTextureGenerator wrap that the old
     * code did by hand is now applied internally, from the sheeted-decal pose the submit carries). So the pass
     * moves here and {@code renderEntireBatch} is deleted -- nothing in the 26.2 tree called it.
     * <p>
     * Ordering is safe because 26.2 runs the whole extract phase ({@code GameRenderer#extract} ->
     * {@code LevelExtractor#extract}) before the whole submit phase ({@code LevelRenderer#submitFeatures}):
     * every corrodent on screen has already contributed to the map by the time any corrodent submits. The map
     * is only ever filled by corrodent extraction, so a non-empty map guarantees at least one corrodent submit
     * this frame -- the first one drains it, and the rest see it empty. That keeps the pre-26.2 de-duplication
     * (two corrodents chewing the same block draw one overlay at the higher progress) without a level hook.
     * <p>
     * The one thing that cannot come across is the NeoForge {@code ModelData} the old call passed: the common
     * module compiles against plain NeoForm, so this uses the vanilla {@code collectParts(RandomSource, List)}.
     * Only blocks with dynamic model data (none of the corrodent's diggable stone) would look different.
     */
    private static void submitDugBlockOverlays(SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (allDugBlocksOnScreen.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            allDugBlocksOnScreen.clear();
            return;
        }
        // Pre-26.2 this was poseStack.translate(-cameraPos) once around the loop; the submit pipeline captures
        // an absolute pose per draw, so build camera-relative poses directly (as LevelRenderer's own
        // submitBlockDestroyAnimation does).
        Vec3 cameraPos = camera.pos;
        BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        RandomSource random = RandomSource.create();
        List<BlockStateModelPart> parts = new ArrayList<>();
        PoseStack poseStack = new PoseStack();
        for (Map.Entry<BlockPos, Integer> posAndInt : allDugBlocksOnScreen.entrySet()) {
            int progress = posAndInt.getValue() - 1;
            if (progress >= 0 && progress < ModelBakery.DESTROY_STAGE_COUNT) {
                BlockPos pos = posAndInt.getKey();
                BlockState blockState = level.getBlockState(pos);
                // renderBreakingTexture used to make this check itself.
                if (blockState.getRenderShape() != RenderShape.MODEL) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.translate(pos.getX() - cameraPos.x, pos.getY() - cameraPos.y, pos.getZ() - cameraPos.z);
                poseStack.translate(blockState.getOffset(pos));
                BlockStateModel model = models.get(blockState);
                random.setSeed(blockState.getSeed(pos));
                model.collectParts(random, parts);
                submitNodeCollector.submitBreakingBlockModel(poseStack, List.copyOf(parts), progress);
                parts.clear();
                poseStack.popPose();
            }
        }
        allDugBlocksOnScreen.clear();
    }

    class LayerGlow extends RenderLayer<LivingEntityRenderState, CorrodentModel> {

        public LayerGlow() {
            super(CorrodentRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, LivingEntityRenderState state, float yRot, float xRot) {
            float alpha = 1.0F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_EYES),
                    this.getParentModel(), state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
        }
    }
    // 26.2 moved culling to the renderer; CorrodentEntity#getBoundingBoxForCulling stopped overriding
    // anything on the port, so the model was culled against its bare hitbox. See TremorsaurusRenderer.
    @Override
    protected AABB getBoundingBoxForCulling(CorrodentEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
