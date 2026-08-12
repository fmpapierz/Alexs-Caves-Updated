package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.server.block.blockentity.AbyssalAltarBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * The altar block has a normal, non-empty block model ({@code AbyssalAltarBlock#getRenderShape} is
 * {@code RenderShape.MODEL}, and {@code assets/alexscaves/models/block/abyssal_altar.json} is a real pedestal), so
 * the pedestal was always visible even while this renderer was a stub -- what went missing was the OFFERED ITEM
 * lying on top of it. Everything below draws only that item.
 * <p>
 * Three things had to change beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit}
 * split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no Level, no partialTick -- so the resolved
 *       item model, the stack-copy count, the random seed, the item angle and the interpolated slide offset are all
 *       extracted up front onto {@link AbyssalAltarRenderState}.</li>
 *   <li>{@code ItemRenderer#render(stack, ctx, leftHand, PoseStack, MultiBufferSource, light, overlay, BakedModel)}
 *       and {@code ItemRenderer#getModel} are gone. Items now resolve through
 *       {@link ItemModelResolver#updateForTopItem} into an {@link ItemStackRenderState}, which is submitted with
 *       {@link ItemStackRenderState#submit} -- the same route vanilla's
 *       {@code CampfireRenderer} (net/minecraft/client/renderer/blockentity/CampfireRenderer.java:71) takes for the
 *       items lying on a campfire.</li>
 *   <li>{@code BakedModel#isGui3d()} no longer exists anywhere in 26.2. Vanilla replaced it with a depth test on the
 *       resolved model's bounding box -- {@code ItemEntityRenderer.FLAT_ITEM_DEPTH_THRESHOLD = 0.0625F}, see
 *       net/minecraft/client/renderer/entity/ItemEntityRenderer.java:23 and :73 -- so the "is this a flat sprite or a
 *       solid model" branch is decided the same way here.</li>
 * </ul>
 * The multi-copy loop is hand-rolled rather than delegated to {@code ItemEntityRenderer.submitMultipleFromCount}:
 * that helper uses vanilla's jitter constants (0.15 / dynamic {@code modelDepth * 1.5} spacing) while this altar
 * used its own (0.25 jitter with an extra {@code -k * 0.1} depth step, and a fixed 0.09375 flat spacing), and the
 * brief is to reproduce the 1.20.1 visual exactly.
 */
public class AbyssalAltarBlockRenderer<T extends AbyssalAltarBlockEntity> implements BlockEntityRenderer<T, AbyssalAltarBlockRenderer.AbyssalAltarRenderState> {

    /**
     * Vanilla's stand-in for the removed {@code BakedModel#isGui3d()}: a resolved item model deeper than one pixel
     * is a solid model, anything thinner is a flat sprite. Mirrors
     * {@code ItemEntityRenderer.FLAT_ITEM_DEPTH_THRESHOLD}.
     */
    private static final float FLAT_ITEM_DEPTH_THRESHOLD = 0.0625F;

    protected final RandomSource random = RandomSource.create();
    private final ItemModelResolver itemModelResolver;

    public AbyssalAltarBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
        // BlockEntityRendererProvider.Context is a record in 26.2, so this is the record accessor (the entity-side
        // Context still spells it getItemModelResolver()).
        this.itemModelResolver = rendererDispatcherIn.itemModelResolver();
    }

    @Override
    public AbyssalAltarRenderState createRenderState() {
        return new AbyssalAltarRenderState();
    }

    @Override
    public void extractRenderState(T altar, AbyssalAltarRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partialTicks, cameraPos, breakProgress);
        // getDisplayStack() is the client-side lagged copy the slide animation plays against -- NOT getItem(0).
        // The two differ for exactly the frames the animation is running, which is the whole point of the effect.
        ItemStack itemStack = altar.getDisplayStack();
        state.modelCount = this.getModelCount(itemStack);
        state.seed = itemStack.isEmpty() ? 0 : Item.getId(itemStack.getItem()) + itemStack.getDamageValue();
        state.itemAngle = altar.getItemAngle();
        // Slides the item outwards while the altar is emptying and inwards while it is filling; the original read
        // the LIVE slot (getItem(0)) here while drawing the lagged display copy, so keep both reads.
        float slideProgress = altar.getSlideProgress(partialTicks);
        state.slideBy = altar.getItem(0).isEmpty() ? 0.5F * (1.0F - slideProgress) : 0.5F * slideProgress;
        // Replaces ItemRenderer#getModel(stack, level, null, 0): same stack, same level, no owner entity, seed 0.
        // updateForTopItem clears the target state first, so an empty display stack leaves it with no layers and
        // submit() below draws nothing -- which is the old `if (!itemStack.isEmpty())` guard.
        this.itemModelResolver.updateForTopItem(state.item, itemStack, ItemDisplayContext.FIXED, altar.getLevel(), null, 0);
        state.gui3d = state.item.getModelBoundingBox().getZsize() > FLAT_ITEM_DEPTH_THRESHOLD;
    }

    @Override
    public void submit(AbyssalAltarRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        this.random.setSeed(state.seed);
        int count = state.modelCount;
        boolean gui3d = state.gui3d;

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.02F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.itemAngle));
        poseStack.translate(0.0F, 0.0F, state.slideBy);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.scale(0.5F, 0.5F, 0.5F);

        if (!gui3d) {
            // The original also computed an X and a Y offset here, but both were literally `-0.0F * ...`, i.e. zero;
            // only the depth centring of the flat-sprite stack does anything.
            poseStack.translate(0.0F, 0.0F, -0.09375F * (count - 1) * 0.5F);
        }

        for (int k = 0; k < count; ++k) {
            poseStack.pushPose();
            if (k > 0) {
                if (gui3d) {
                    float xo = (this.random.nextFloat() * 2.0F - 1.0F) * 0.25F;
                    float yo = (this.random.nextFloat() * 2.0F - 1.0F) * 0.25F;
                    float zo = (this.random.nextFloat() * 2.0F - 1.0F) * 0.25F;
                    poseStack.translate(xo, yo, zo - k * 0.1F);
                } else {
                    float xo = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
                    float yo = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
                    poseStack.translate(xo, yo, 0.0F);
                }
            }
            // Light comes from the block entity's own position (was combinedLightIn); outlineColor 0 is "no
            // outline", matching CampfireRenderer. No ARGB colour or tint is involved anywhere in this renderer,
            // so 26.2's removal of the implicit alpha fixup cannot bite here.
            state.item.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
            if (!gui3d) {
                poseStack.translate(0.0F, 0.0F, 0.09375F);
            }
        }

        poseStack.popPose();
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against this
     * box and its default is the block's own unit cube, but the offered item floats at y ~= 1.02 and slides up to
     * 0.5 blocks horizontally out of the pedestal (plus its own 0.25 half-extent), so it can be on screen while the
     * altar block is not. 26.2 moved this hook off BlockEntity, which is why
     * {@code AbyssalAltarBlockEntity#getRenderBoundingBox} (AbyssalAltarBlockEntity.java:160) no longer has any
     * effect -- this is the port of that box, widened horizontally to cover the slide. Deliberately NOT annotated
     * {@code @Override}: the method does not exist on Fabric, where this is simply an unused method.
     */
    public AABB getRenderBoundingBox(T altar) {
        BlockPos pos = altar.getBlockPos();
        return new AABB(pos.getX() - 1, pos.getY(), pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2);
    }

    protected int getModelCount(ItemStack stack) {
        int i = 1;
        if (stack.getCount() > 48) {
            i = 5;
        } else if (stack.getCount() > 32) {
            i = 4;
        } else if (stack.getCount() > 16) {
            i = 3;
        } else if (stack.getCount() > 1) {
            i = 2;
        }
        return i;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    public static class AbyssalAltarRenderState extends BlockEntityRenderState {
        /**
         * Resolved model of the altar's display stack. Safe as a live field: block entity render states are built
         * fresh every frame ({@code BlockEntityRenderDispatcher} calls {@code createRenderState()} immediately
         * before every {@code extractRenderState}), so nothing is shared between block entities or between frames.
         */
        public final ItemStackRenderState item = new ItemStackRenderState();
        /** How many copies of the model to stack, from the stack size (see getModelCount). */
        public int modelCount = 1;
        /** Item-identity seed for the per-copy jitter, as in the original: Item.getId(item) + damage. */
        public int seed;
        /** Degrees about Y, from whoever last interacted with the altar. */
        public float itemAngle;
        /** Already-interpolated outward slide along the rotated local Z, in blocks. */
        public float slideBy;
        /** 26.2 stand-in for BakedModel#isGui3d(): resolved model depth > one pixel. */
        public boolean gui3d;
    }
}
