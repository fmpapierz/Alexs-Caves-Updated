package com.github.alexmodguy.alexscaves.client.render.entity;

import net.minecraft.world.phys.AABB;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningBoltData;
import com.github.alexmodguy.alexscaves.citadel.client.render.LightningRender;
import com.github.alexmodguy.alexscaves.client.model.MagnetronModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.entity.living.MagnetronEntity;
import com.github.alexmodguy.alexscaves.server.entity.living.MagnetronPartEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetronJoint;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;


public class MagnetronRenderer extends MobRenderer<MagnetronEntity, MagnetronRenderer.RenderState, MagnetronModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron.png");
    private static final Identifier TEXTURE_GLOW_RED = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron_glow_red.png");
    private static final Identifier TEXTURE_GLOW_BLUE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron_glow_blue.png");
    private static final Identifier TEXTURE_GLOW_EYES = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/magnetron_glow_eyes.png");
    private static final Vector4f RED = new Vector4f(0.9F, 0.2F, 0.2F, 1F);
    private static final Vector4f BLUE = new Vector4f(0.2F, 0.2F, 0.8F, 1F);
    private final Map<UUID, LightningRender> lightningRenderMap = new HashMap<>();

    public MagnetronRenderer(EntityRendererProvider.Context renderManagerIn) {
        super(renderManagerIn, new MagnetronModel(), 0.8F);
        this.addLayer(new LayerGlow());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    /**
     * The multipart body is driven entirely from here, because every input to it (the part entities, their
     * interpolated positions, the attack pose) lives on the entity and {@code submit} only sees the render
     * state. That includes feeding the lightning bolts: {@code LightningRender.update} is a once-per-frame
     * bookkeeping call and extract is the once-per-frame pass.
     */
    @Override
    public void extractRenderState(MagnetronEntity entity, RenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.parts.clear();
        state.lightningRender = getLightingRender(entity.getUUID());
        float yaw = entity.yBodyRotO + (entity.yBodyRot - entity.yBodyRotO) * partialTicks;
        if (!entity.isFunctionallyMultipart() || entity.allParts.length == 0) {
            if (!entity.isAlive()) {
                lightningRenderMap.remove(entity.getUUID());
            }
            return;
        }
        double x = state.x;
        double y = state.y;
        double z = state.z;
        Entity rShoulder = entity, lShoulder = entity, rElbow = entity, lElbow = entity;
        Entity rHand = entity, lHand = entity, rKnee = entity, lKnee = entity, rFoot = entity, lFoot = entity;
        float poseProgress = entity.getAttackPoseProgress(1.0F);
        for (MagnetronPartEntity part : entity.allParts) {
            BlockState blockstate = part.getVisualBlockState();
            if (blockstate != null) {
                if (blockstate.hasProperty(HorizontalDirectionalBlock.FACING)) {
                    blockstate = blockstate.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
                }
                if (blockstate.hasProperty(BlockStateProperties.FACING)) {
                    blockstate = blockstate.setValue(BlockStateProperties.FACING, Direction.DOWN);
                }
                boolean weaponHand = blockstate.is(ACTagRegistry.MAGNETRON_WEAPONS) && part.getJoint() == MagnetronJoint.HAND;
                state.parts.add(new PartDraw(
                        Mth.lerp(partialTicks, part.xOld, part.getX()) - x,
                        Mth.lerp(partialTicks, part.yOld, part.getY()) - y,
                        Mth.lerp(partialTicks, part.zOld, part.getZ()) - z,
                        blockstate,
                        part,
                        blockstate.hasProperty(HorizontalDirectionalBlock.FACING)
                                ? -blockstate.getValue(HorizontalDirectionalBlock.FACING).toYRot() : Float.NaN,
                        weaponHand,
                        weaponHand && entity.getAttackPose().isRotatedJoint(part.getJoint(), part.left),
                        weaponHand && entity.getPrevAttackPose().isRotatedJoint(part.getJoint(), part.left),
                        poseProgress,
                        yaw));
            }
            switch (part.getJoint()) {
                case SHOULDER -> {
                    if (part.left) lShoulder = part; else rShoulder = part;
                }
                case ELBOW -> {
                    if (part.left) lElbow = part; else rElbow = part;
                }
                case HAND -> {
                    if (part.left) lHand = part; else rHand = part;
                }
                case KNEE -> {
                    if (part.left) lKnee = part; else rKnee = part;
                }
                case FOOT -> {
                    if (part.left) lFoot = part; else rFoot = part;
                }
                default -> {
                }
            }
        }
        LightningRender lightningRender = state.lightningRender;
        spawnLightningBetweenEntities(entity, rShoulder, 0.5F, lightningRender, BLUE, partialTicks, entity.lightningAnimOffsets[0]);
        spawnLightningBetweenEntities(entity, lShoulder, 0.5F, lightningRender, RED, partialTicks, entity.lightningAnimOffsets[1]);
        spawnLightningBetweenEntities(rShoulder, rElbow, 0.5F, lightningRender, BLUE, partialTicks, Vec3.ZERO);
        spawnLightningBetweenEntities(rElbow, rHand, 0.0F, lightningRender, BLUE, partialTicks, Vec3.ZERO);
        spawnLightningBetweenEntities(lShoulder, lElbow, 0.0F, lightningRender, RED, partialTicks, Vec3.ZERO);
        spawnLightningBetweenEntities(lElbow, lHand, 0.0F, lightningRender, RED, partialTicks, Vec3.ZERO);
        spawnLightningBetweenEntities(entity, rKnee, 0.5F, lightningRender, BLUE, partialTicks, entity.lightningAnimOffsets[2]);
        spawnLightningBetweenEntities(entity, lKnee, 0.5F, lightningRender, RED, partialTicks, entity.lightningAnimOffsets[3]);
        spawnLightningBetweenEntities(rKnee, rFoot, 0.0F, lightningRender, BLUE, partialTicks, Vec3.ZERO);
        spawnLightningBetweenEntities(lKnee, lFoot, 0.0F, lightningRender, RED, partialTicks, Vec3.ZERO);

        Vec3 lightningHeadFrom = entity.getPosition(partialTicks).add(0, 0.5F, 0);
        float yawRadian = (float) Math.toRadians(-yaw);
        Vec3 lHeadFrom = lightningHeadFrom.add(new Vec3(0.2, 1, 0).yRot(yawRadian));
        Vec3 rHeadFrom = lightningHeadFrom.add(new Vec3(-0.2, 1, 0).yRot(yawRadian));
        spawnLightningBetweenVecs(entity, lightningHeadFrom.add(entity.lightningAnimOffsets[4]), lHeadFrom, lightningRender, BLUE, partialTicks);
        spawnLightningBetweenVecs(entity, lightningHeadFrom.add(entity.lightningAnimOffsets[5]), rHeadFrom, lightningRender, RED, partialTicks);

        if (!entity.isAlive()) {
            lightningRenderMap.remove(entity.getUUID());
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        poseStack.pushPose();
        for (PartDraw part : state.parts) {
            poseStack.pushPose();
            poseStack.translate(part.x, part.y, part.z);
            poseStack.translate(-0.5D, 0D, -0.5D);
            if (!Float.isNaN(part.facingYRot)) {
                poseStack.translate(0.5D, 0.5D, 0.5D);
                poseStack.mulPose(Axis.YP.rotationDegrees(part.facingYRot));
                poseStack.translate(-0.5D, -0.5D, -0.5D);
            }
            if (part.weaponHand) {
                poseStack.translate(0.5D, 0.5D, 0.5D);
                poseStack.mulPose(Axis.YP.rotationDegrees(-part.bodyYaw));
                if (part.rotateForPose) {
                    poseStack.mulPose(Axis.XN.rotationDegrees(90 * part.poseProgress));
                }
                if (part.rotateForPrevPose) {
                    poseStack.mulPose(Axis.XN.rotationDegrees(90 * (1F - part.poseProgress)));
                }
                poseStack.translate(-0.5D, -0.5D, -0.5D);
            }
            ACEntityRenderHelper.submitBlock(submitNodeCollector, poseStack, part.blockState, part.part, state.outlineColor);
            poseStack.popPose();
        }
        if (state.lightningRender != null) {
            poseStack.pushPose();
            // The bolts carry absolute world coordinates, so back the pose out of the entity translation the
            // dispatcher applied and leave it at the world origin in camera space.
            poseStack.translate(-state.x, -state.y, -state.z);
            state.lightningRender.submit(ACEntityRenderHelper.partialTick(state), poseStack, submitNodeCollector);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void spawnLightningBetweenVecs(MagnetronEntity entityIn, Vec3 from, Vec3 end, LightningRender lightningRender, Vector4f color, float partialTicks) {
        float size = 0.1F;
        LightningBoltData.BoltRenderInfo blueBoltData = new LightningBoltData.BoltRenderInfo(0.05F, 0.05F, 0.0F, 0.0F, color, 0.3F);
        LightningBoltData bolt1 = new LightningBoltData(blueBoltData, from, end, 4)
                .size(size)
                .lifespan(2)
                .spawn(LightningBoltData.SpawnFunction.NO_DELAY)
                .fade(LightningBoltData.FadeFunction.fade(0.75F));
        if (!Minecraft.getInstance().isPaused()) {
            lightningRender.update(entityIn, bolt1, partialTicks);
        }
    }

    private void spawnLightningBetweenEntities(Entity start, Entity end, float centerUp, LightningRender lightningRender, Vector4f color, float partialTicks, Vec3 offset) {
        int segCount = 14;
        float spreadFactor = 0.05F;
        float size = 0.15F;
        Vec3 sizeAdjust = new Vec3(size, size, size);
        LightningBoltData.BoltRenderInfo blueBoltData = new LightningBoltData.BoltRenderInfo(0.05F, spreadFactor, 0.0F, 0.0F, color, 0);
        LightningBoltData bolt1 = new LightningBoltData(blueBoltData, start.getPosition(partialTicks).add(sizeAdjust).add(offset.x, offset.y + centerUp, offset.z), end.getPosition(partialTicks).add(0, 0.5F, 0), segCount)
                .size(size)
                .lifespan(2)
                .spawn(LightningBoltData.SpawnFunction.NO_DELAY)
                .fade(LightningBoltData.FadeFunction.fade(0.75F));
        if (!Minecraft.getInstance().isPaused()) {
            lightningRender.update(end, bolt1, partialTicks);
        }
    }

    private LightningRender getLightingRender(UUID uuid) {
        return lightningRenderMap.computeIfAbsent(uuid, u -> new LightningRender());
    }

    @Override
    public Identifier getTextureLocation(RenderState state) {
        return TEXTURE;
    }

    /** One part block, with its transform resolved at extract time. {@code facingYRot} is NaN when the block has no horizontal facing. */
    private record PartDraw(double x, double y, double z, BlockState blockState, MagnetronPartEntity part, float facingYRot,
                            boolean weaponHand, boolean rotateForPose, boolean rotateForPrevPose, float poseProgress, float bodyYaw) {
    }

    public static class RenderState extends LivingEntityRenderState {
        public final List<PartDraw> parts = new ArrayList<>();
        public @Nullable LightningRender lightningRender;
    }

    class LayerGlow extends RenderLayer<RenderState, MagnetronModel> {

        public LayerGlow() {
            super(MagnetronRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderState state, float yRot, float xRot) {
            MagnetronModel model = this.getParentModel();
            float ageInTicks = state.ageInTicks;
            float alpha1 = (float) (Math.sin(ageInTicks * 0.1F)) * 0.5F + 0.5F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW_BLUE),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha1));
            float alpha2 = (float) (Math.cos(ageInTicks * 0.1F)) * 0.5F + 0.5F;
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, ACRenderTypes.getEyesAlphaEnabled(TEXTURE_GLOW_RED),
                    model, state, lightCoords, ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha2));
            ACEntityRenderHelper.submitLayer(submitNodeCollector, poseStack, RenderTypes.eyes(TEXTURE_GLOW_EYES),
                    model, state, lightCoords, -1);
        }
    }
    // 26.2 moved culling to the renderer; MagnetronEntity#getBoundingBoxForCulling stopped overriding
    // anything on the port, so the model was culled against its bare hitbox. See TremorsaurusRenderer.
    @Override
    protected AABB getBoundingBoxForCulling(MagnetronEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

}
