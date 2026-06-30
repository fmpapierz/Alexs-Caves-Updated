package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.server.block.blockentity.AmberMonolithBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

public class AmberMonolithBlockRenderer<T extends AmberMonolithBlockEntity> implements BlockEntityRenderer<T, BlockEntityRenderState> {

    protected final RandomSource random = RandomSource.create();

    public AmberMonolithBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): port draw to submit pipeline. Needs a custom BlockEntityRenderState carrying the display
        // Entity (or its extracted EntityRenderState), age and rotation. Previous logic: translate above monolith,
        // scale to fit bb size, spin, then render the entity model frozen in amber (see renderEntityInAmber below).
    }

    // TODO(26.2-render): in 26.2 entities render through extracted EntityRenderStates submitted via
    // EntityRenderDispatcher#submit; LivingEntityRenderer#getModel()/Model#setupAnim(entity,...)/Model#renderToBuffer
    // and MultiBufferSource are gone. Reimplement by extracting the display entity's render state, tweaking the model
    // (young/riding/attackTime, SauropodBaseModel.straighten, HumanoidModel.crouching) and submitting it with an amber
    // tint (ColorUtil.packColor(0.3,0.16,0.2,transparency)) via SubmitNodeCollector. Original signature preserved in git.
    public static <E extends Entity> void renderEntityInAmber(E entityIn, double x, double y, double z, float yaw, float partialTicks, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, float transparency) {
        // TODO(26.2-render): stubbed; see class note.
    }
}
