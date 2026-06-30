package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.CandyCaneHookModel;
import com.github.alexmodguy.alexscaves.server.entity.item.CandyCaneHookEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class CandyCaneHookRenderer extends EntityRenderer<CandyCaneHookEntity, EntityRenderState> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/candy_cane_hook.png");
    private static final CandyCaneHookModel MODEL = new CandyCaneHookModel();

    private static final float LICORICE_COLOR_1_R = 80 / 255F;
    private static final float LICORICE_COLOR_1_G = 0;
    private static final float LICORICE_COLOR_1_B = 104 / 255F;
    private static final float LICORICE_COLOR_2_R = 34 / 255F;
    private static final float LICORICE_COLOR_2_G = 0;
    private static final float LICORICE_COLOR_2_B = 45 / 255F;

    public CandyCaneHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public boolean shouldRender(CandyCaneHookEntity entity, Frustum camera, double x, double y, double z) {
        if (super.shouldRender(entity, camera, x, y, z)) {
            return true;
        } else {
            Entity owner = entity.getOwner();
            if (owner != null) {
                Vec3 vec31 = entity.getPosition(1.0F);
                Vec3 vec32 = owner.getPosition(1.0F);
                return camera.isVisible(new AABB(vec31.x, vec31.y, vec31.z, vec32.x, vec32.y, vec32.z));
            }
            return false;
        }
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): submit the candy cane hook model and the licorice string back to the player.
        // Was: rotate by yaw/pitch, shake wobble, MODEL.setupAnim(entity, ...), submit via
        // RenderType.entityCutoutNoCull(TEXTURE); then fishing-rod-style line from the player's hand
        // (first/third person camera math) drawn with renderLicoriceString(...). All of this is
        // entity/player-derived and needs a custom render state + submit-pipeline reimplementation.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }


    public void renderLicoriceString(CandyCaneHookEntity from, Vec3 fromVec, PoseStack poseStack, MultiBufferSource bufferSource, Vec3 to) {
        poseStack.pushPose();
        double d3 = fromVec.x;
        double d4 = fromVec.y;
        double d5 = fromVec.z;
        poseStack.translate(d3, d4, d5);
        float f = (float) (to.x - d3);
        float f1 = (float) (to.y - d4);
        float f2 = (float) (to.z - d5);
        VertexConsumer vertexconsumer = bufferSource.getBuffer(RenderTypes.leash());
        Matrix4f matrix4f = poseStack.last().pose();
        BlockPos blockpos = BlockPos.containing(fromVec);
        BlockPos blockpos1 = BlockPos.containing(to);
        int i = from.level().getBrightness(LightLayer.BLOCK, blockpos);
        int j = from.level().getBrightness(LightLayer.BLOCK, blockpos1);
        int k = from.level().getBrightness(LightLayer.SKY, blockpos);
        int l = from.level().getBrightness(LightLayer.SKY, blockpos1);
        for (int i1 = 0; i1 <= 32; ++i1) {
            float width = 0.07F - (i1 / 32F) * 0.035F;
            addLicoriceStringVertexPair(vertexconsumer, matrix4f, f, f1, f2, i, j, k, l, 0.2F, width, width, width, i1);
        }
        poseStack.popPose();
    }

    private static void addLicoriceStringVertexPair(VertexConsumer vertexConsumer, Matrix4f matrix4f, float x, float y, float z, int blockLightFrom, int blockLightTo, int skyLightFrom, int skyLightTo, float height, float yWidth, float xWidth, float zWidth, int vertIndex) {
        float f = (float) vertIndex / 32.0F;
        int i = (int) Mth.lerp(f, (float) blockLightFrom, (float) blockLightTo);
        int j = (int) Mth.lerp(f, (float) skyLightFrom, (float) skyLightTo);
        int k = LightCoordsUtil.pack(i, j);
        boolean colorScheme = vertIndex % 2 == 0;
        float f2 = colorScheme ? LICORICE_COLOR_1_R : LICORICE_COLOR_2_R;
        float f3 = colorScheme ? LICORICE_COLOR_1_G : LICORICE_COLOR_2_G;
        float f4 = colorScheme ? LICORICE_COLOR_1_B : LICORICE_COLOR_2_B;
        float f5 = x * f;
        float f6 = y < 0.0F ? y * f * f : y - y * (1.0F - f) * (1.0F - f);
        float f7 = z * f;
        vertexConsumer.addVertex(matrix4f, f5 - xWidth, f6 + yWidth, f7 + zWidth).setColor(f2, f3, f4, 1.0F).setLight(k);
        vertexConsumer.addVertex(matrix4f, f5 + xWidth, f6 + height - yWidth, f7 - zWidth).setColor(f2, f3, f4, 1.0F).setLight(k);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TEXTURE;
    }

}
