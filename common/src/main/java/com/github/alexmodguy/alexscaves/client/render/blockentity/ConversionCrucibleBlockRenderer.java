package com.github.alexmodguy.alexscaves.client.render.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ConversionCrucibleModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.entity.SugarStaffHexRenderer;
import com.github.alexmodguy.alexscaves.server.block.blockentity.ConversionCrucibleBlockEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 26.2 submit-pipeline rewrite of the pre-26.2 {@code render(...)}.
 * <p>
 * {@code ConversionCrucibleBlock#getRenderShape} is {@link net.minecraft.world.level.block.RenderShape#INVISIBLE}
 * and {@code assets/alexscaves/models/block/conversion_crucible.json} has no elements -- this renderer IS the
 * entire visual, which is why the unported stub left a selectable, collidable but completely invisible block.
 * <p>
 * What it draws, in the original's order:
 * <ol>
 *   <li>the gold crucible body ({@code TEXTURE}, entity cutout), animated by splash/conversion progress;</li>
 *   <li>while converting, five stacked, rotating, biome-coloured hex quads rising out of the bowl;</li>
 *   <li>when it holds any biome sauce, the sauce surface ({@code TEXTURE_FLUID}) tinted with the biome colour;</li>
 *   <li>the beam shell ({@code TEXTURE_OVERLAY}), whose alpha pulses with splash/conversion progress;</li>
 *   <li>and, while it is asking for an item: a ghost of that item spinning above the bowl, the item's name in
 *       8x-outlined text above that, and a camera-facing light cone under it.</li>
 * </ol>
 * Port notes beyond the mechanical {@code render} -> {@code extractRenderState} + {@code submit} split:
 * <ul>
 *   <li>{@code submit()} gets only the render state -- no BlockEntity, no Level, no partialTick -- so every
 *       progress value, the biome colour, the fill level, the display text (already laid out to a
 *       {@link FormattedCharSequence} plus its pixel width) and the display item's baked quads are all extracted
 *       up front onto {@link ConversionCrucibleRenderState}.</li>
 *   <li>{@link ConversionCrucibleModel} is a Citadel {@code AdvancedEntityModel}: its geometry lives in
 *       {@code AdvancedModelBox}es behind an EMPTY vanilla {@code root} ModelPart, so
 *       {@code SubmitNodeCollector#submitModel} would compile and draw nothing. All three model passes go
 *       through {@link ACEntityRenderHelper#submit} ({@code submitCustomGeometry}) instead.</li>
 *   <li>{@code MODEL} is a shared static and {@code submitCustomGeometry} DEFERS the draw, so the pose is handed
 *       over as the helper's {@code beforeRender} hook (see {@link #posing}). The original relied on the model
 *       keeping its pose between its three immediate {@code renderToBuffer} calls and only toggled the
 *       beam/sauce visibility flags between them; each deferred pass therefore has to re-apply the whole
 *       sequence -- {@code setupAnim} (which resets to the default pose), {@code setFilledLevel} (which is a
 *       {@code +=} on the reset value) and then its own hide flags.</li>
 *   <li>Colours are ARGB ints in 26.2 and {@code Font} no longer fixes up a missing alpha, so every colour goes
 *       through {@link ARGB}.</li>
 * </ul>
 */
public class ConversionCrucibleBlockRenderer<T extends ConversionCrucibleBlockEntity> implements BlockEntityRenderer<T, ConversionCrucibleBlockRenderer.ConversionCrucibleRenderState> {

    private static final ConversionCrucibleModel MODEL = new ConversionCrucibleModel();
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/conversion_crucible.png");
    private static final Identifier TEXTURE_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/conversion_crucible_active.png");
    private static final Identifier TEXTURE_FLUID = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/conversion_crucible_fluid.png");
    private static final Identifier TEXTURE_HEX = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/sugar_staff_hex.png");

    /**
     * The original passed a bare {@code 240} for the item, the text and the light cone, i.e. block light 15 /
     * sky light 0; {@code pack} spells that out. Kept verbatim rather than "fixed" to full-bright.
     */
    private static final int GLOW_LIGHT = LightCoordsUtil.pack(15, 0);

    private final ItemModelResolver itemModelResolver;
    private final Font font;

    public ConversionCrucibleBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
        this.itemModelResolver = rendererDispatcherIn.itemModelResolver();
        this.font = rendererDispatcherIn.font();
    }

    @Override
    public ConversionCrucibleRenderState createRenderState() {
        return new ConversionCrucibleRenderState();
    }

    @Override
    public void extractRenderState(T crucible, ConversionCrucibleRenderState state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(crucible, state, partialTicks, cameraPos, breakProgress);
        state.conversionProgress = crucible.getConversionProgress(partialTicks);
        state.splashProgress = crucible.getSplashProgress(partialTicks);
        state.showItemProgress = crucible.getItemDisplayProgress(partialTicks) * (1.0F - state.splashProgress);
        state.ageInTicks = crucible.tickCount + partialTicks;
        state.filledLevel = crucible.getFilledLevel();
        state.convertingToColor = crucible.getConvertingToColor();

        state.displayText = null;
        state.displayTextWidth = 0;
        state.itemModel.clear();
        if (state.showItemProgress > 0.0F) {
            // Both of these need the level / the font, neither of which submit() can reach.
            ItemStack displayStack = crucible.getDisplayItem();
            if (!displayStack.isEmpty()) {
                // ItemDisplayContext.NONE and seed 0 mirror the original's
                // ItemRenderer#getModel(stack, level, null, 0) + raw-quad draw: no display transform was ever
                // applied, the transform below the item comes entirely from the pose stack.
                this.itemModelResolver.updateForTopItem(state.itemModel, displayStack, ItemDisplayContext.NONE, crucible.getLevel(), null, 0);
            }
            Component text = crucible.getDisplayText();
            if (text != null) {
                state.displayText = text.getVisualOrderText();
                state.displayTextWidth = this.font.width(text);
            }
        }
    }

    @Override
    public void submit(ConversionCrucibleRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // Copied into locals: the deferred geometry lambdas must not reach back into the state object.
        final float conversionProgress = state.conversionProgress;
        final float splashProgress = state.splashProgress;
        final float showItemProgress = state.showItemProgress;
        final float ageInTicks = state.ageInTicks;
        final int filledLevel = state.filledLevel;
        final int lightCoords = state.lightCoords;
        final float conversionProgressSqrt = (float) Math.sqrt(conversionProgress);

        final int intcolor = state.convertingToColor;
        // Same channel split as the original; its char-literal green mask is spelled 65280 here.
        final float r = (float) ((intcolor & 16711680) >> 16) / 255.0F;
        final float g = (float) ((intcolor & 65280) >> 8) / 255.0F;
        final float b = (float) ((intcolor & 255) >> 0) / 255.0F;
        final float bob1 = (float) (Math.sin(ageInTicks * 0.5F) * 0.25F) + 0.75F;
        final float bob2 = ((float) (Math.sin(ageInTicks * 0.25F) * 0.25F) + 0.75F) * 0.4F;

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-180));

        // Crucible body. -1 is the original's opaque white (1,1,1,1) tint.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(TEXTURE), MODEL,
                lightCoords, OverlayTexture.NO_OVERLAY, -1,
                posing(splashProgress, conversionProgress, ageInTicks, filledLevel, true, true));

        // Conversion hexes. Still inside the 180-degree X flip, exactly as the original: the translate below
        // therefore moves DOWN into the bowl in world space and the per-hex step moves the stack back up.
        if (conversionProgress > 0) {
            poseStack.pushPose();
            poseStack.translate(0, 1.3F, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(ageInTicks * 15.0F));
            poseStack.scale(15 * conversionProgress, 15 * conversionProgress, 15 * conversionProgress);
            for (int i = 0; i < 5; i++) {
                float f = (1F - i / 5F) * 0.5F;
                float bob3 = (float) (Math.sin(ageInTicks * 0.5F + i) * 0.005F);
                SugarStaffHexRenderer.renderHex(submitNodeCollector, poseStack, ACRenderTypes.getVoidBeingCloud(TEXTURE_HEX), f * conversionProgressSqrt, r, g, b);
                poseStack.translate(0, -0.005F - bob3 * 0.03F, 0);
            }
            poseStack.popPose();
        }

        // Biome sauce surface.
        if (filledLevel > 0) {
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getVoidBeingCloud(TEXTURE_FLUID), MODEL,
                    lightCoords, OverlayTexture.NO_OVERLAY, colorOf(1.0F, r, g, b),
                    posing(splashProgress, conversionProgress, ageInTicks, filledLevel, true, false));
        }

        // Beam shell: pulses while converting, flashes on every splash.
        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, ACRenderTypes.getVoidBeingCloud(TEXTURE_OVERLAY), MODEL,
                lightCoords, OverlayTexture.NO_OVERLAY, colorOf(Math.max(splashProgress, bob1 * conversionProgress), r, g, b),
                posing(splashProgress, conversionProgress, ageInTicks, filledLevel, false, true));
        poseStack.popPose();

        if (showItemProgress <= 0.0F) {
            return;
        }
        final float cameraY = camera.yRot;
        final float lightLength = 1.25F + bob2;
        final float lightWidth = 0.35F;
        // The original translated without pushing (it was the last thing render() did); balanced here because
        // submit() shares the caller's pose stack.
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.25F, 0.5F);

        // Ghost of the item the crucible is asking for.
        List<List<BakedQuad>> itemQuads = state.itemModel.quadLists();
        if (!itemQuads.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(-0.15F, bob2 - 0.15F, -0.15F);
            poseStack.scale(0.35F, 0.35F, 0.35F);
            poseStack.translate(0.5F, 0.0, 0.5F);
            poseStack.mulPose(Axis.YN.rotationDegrees(ageInTicks * 3.0F));
            poseStack.translate(-0.5F, 0.0, -0.5F);
            int itemColor = colorOf(showItemProgress * 0.35F, r, g, b);
            for (List<BakedQuad> layer : itemQuads) {
                submitItemQuads(submitNodeCollector, poseStack, layer, itemColor);
            }
            poseStack.popPose();
        }

        // Its name, white with a biome-coloured 8x outline.
        FormattedCharSequence text = state.displayText;
        if (text != null) {
            poseStack.pushPose();
            poseStack.translate(0F, 0.45F + bob2, 0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180 - cameraY));
            poseStack.mulPose(Axis.XP.rotationDegrees(180));
            poseStack.scale(0.02F, 0.02F, 0.02F);
            float f = (float) (-state.displayTextWidth / 2);
            // submitText with a non-zero outlineColor is 26.2's Font#drawInBatch8xOutline: TextFeatureRenderer
            // prepares prepare8xTextOutline + the text itself, and overrides displayMode to NORMAL /
            // POLYGON_OFFSET exactly as the old helper did (so the displayMode passed here is unused).
            submitNodeCollector.submitText(poseStack, f, 0.0F, text, false, Font.DisplayMode.NORMAL, GLOW_LIGHT,
                    ARGB.color(Mth.clamp((int) (showItemProgress * 255), 4, 255), 255, 255, 255),
                    0,
                    ARGB.color(Mth.clamp((int) (showItemProgress * 200), 4, 255), (int) (r * 255), (int) (g * 255), (int) (b * 255)));
            poseStack.popPose();
        }

        // Camera-facing light cone shining up out of the bowl at the item.
        poseStack.pushPose();
        poseStack.translate(0F, -1.1F, 0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - cameraY));
        final int coneRed = Mth.clamp((int) (r * 255), 0, 255);
        final int coneGreen = Mth.clamp((int) (g * 255), 0, 255);
        final int coneBlue = Mth.clamp((int) (b * 255), 0, 255);
        // The original asked for alpha "12 * showItemProgress" on a 0..1-scale color(float...) call, i.e. up to
        // 3060 once scaled to bytes, which 1.20's BufferBuilder silently truncated to a byte (a near-opaque
        // value that flickered to 0 whenever it crossed a multiple of 256). Clamped instead of reproducing the
        // wrap: the intent -- an opaque origin fading to nothing at the rim -- is what the clamp gives.
        final int originAlpha = Mth.clamp((int) (12.0F * showItemProgress * 255.0F), 0, 255);
        // getCrucibleItemBeam is RenderPipelines.LIGHTNING, i.e. DefaultVertexFormat.POSITION_COLOR: the
        // original's uv / overlayCoords / uv2 / normal calls had no element to write to and are dropped.
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getCrucibleItemBeam(), (pose, vertexConsumer) -> {
            vertexConsumer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(coneRed, coneGreen, coneBlue, originAlpha);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * lightWidth, lightLength, 0.0F).setColor(coneRed, coneGreen, coneBlue, 0);
            vertexConsumer.addVertex(pose, ACMath.HALF_SQRT_3 * lightWidth, lightLength, 0.0F).setColor(coneRed, coneGreen, coneBlue, 0);
            vertexConsumer.addVertex(pose, -ACMath.HALF_SQRT_3 * lightWidth, lightLength, 0.0F).setColor(coneRed, coneGreen, coneBlue, 0);
        });
        poseStack.popPose();

        poseStack.popPose();
    }

    /**
     * The per-pass pose hook for the shared static {@code MODEL}. Run inside the deferred geometry lambda, so
     * every pass re-applies the full sequence rather than relying on state left behind by the previous pass.
     * {@code setupAnim} resets to the default pose first and {@code setFilledLevel} adds to that reset value,
     * so this is idempotent; {@code resetToDefaultPose} does not touch {@code showModel}, so the hide flags
     * have to be set here too.
     */
    private static Runnable posing(float splashProgress, float conversionProgress, float ageInTicks, int filledLevel, boolean hideBeam, boolean hideSauce) {
        return () -> {
            MODEL.setupAnim(null, splashProgress, conversionProgress, ageInTicks, 0, 0);
            MODEL.setFilledLevel(filledLevel);
            MODEL.hideBeam(hideBeam);
            MODEL.hideSauce(hideSauce);
        };
    }

    /**
     * Draws one item-model layer with a flat colour, the 26.2 stand-in for the original's
     * {@code ModelBlockRenderer.renderModel} + {@code VertexConsumer#putBulkData(..., readExistingColor=false)}
     * loop. The item cannot go through {@code ItemStackRenderState#submit}: that path picks the render type per
     * quad from {@code materialInfo().itemRenderType()} and can only tint quads that declare a tint index,
     * whereas this draw needs every quad on {@code ACRenderTypes.getTeslaBulb} at one biome colour and alpha.
     * The atlas comes off the quads themselves rather than being hard-coded to
     * {@code TextureAtlas.LOCATION_BLOCKS} like the original, because 26.2 split item textures onto their own
     * atlas ({@code CuboidItemModelWrapper#validateAtlasUsage} guarantees one atlas per layer).
     */
    private static void submitItemQuads(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, List<BakedQuad> quads, int color) {
        if (quads.isEmpty()) {
            return;
        }
        Identifier atlas = quads.get(0).materialInfo().sprite().atlasLocation();
        submitNodeCollector.submitCustomGeometry(poseStack, ACRenderTypes.getTeslaBulb(atlas), (pose, vertexConsumer) -> {
            QuadInstance quadInstance = new QuadInstance();
            quadInstance.setColor(color);
            quadInstance.setLightCoords(GLOW_LIGHT);
            quadInstance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            for (BakedQuad quad : quads) {
                vertexConsumer.putBakedQuad(pose, quad, quadInstance);
            }
        });
    }

    /** The original's {@code renderToBuffer(..., r, g, b, a)} floats, clamped and packed the 26.2 way. */
    private static int colorOf(float alpha, float r, float g, float b) {
        return ARGB.colorFromFloat(Mth.clamp(alpha, 0.0F, 1.0F), Mth.clamp(r, 0.0F, 1.0F), Mth.clamp(g, 0.0F, 1.0F), Mth.clamp(b, 0.0F, 1.0F));
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /**
     * NeoForge-only ({@code IBlockEntityRendererExtension}): NeoForge frustum-tests every block entity against
     * this box and its default is the block's unit cube, but the crucible draws a beam and a name tag well
     * above itself and the conversion field reaches far past the block. Same box the pre-26.2
     * {@code ConversionCrucibleBlockEntity#getRenderBoundingBox} declared -- 26.2 moved this onto the renderer,
     * so the one still sitting on the block entity is dead code. Deliberately NOT annotated {@code @Override}:
     * the method does not exist on Fabric, where this is simply an unused method.
     */
    public AABB getRenderBoundingBox(T crucible) {
        BlockPos pos = crucible.getBlockPos();
        int f = 16;
        return new AABB(pos.getX() - f, pos.getY(), pos.getZ() - f, pos.getX() + f, pos.getY() + 3, pos.getZ() + f);
    }

    public static class ConversionCrucibleRenderState extends BlockEntityRenderState {
        public float conversionProgress;
        public float splashProgress;
        public float showItemProgress;
        public float ageInTicks;
        public int filledLevel;
        public int convertingToColor;
        /** Already laid out in extract: submit() has no Font-bearing context of its own. */
        @Nullable
        public FormattedCharSequence displayText;
        public int displayTextWidth;
        public final CapturingItemRenderState itemModel = new CapturingItemRenderState();
    }

    /**
     * An {@link ItemStackRenderState} that keeps a handle on each layer's quad list so the quads can be drawn
     * by hand with a custom render type (see {@code submitItemQuads}). {@code ItemStackRenderState} exposes no
     * getter for its layers, but {@code newLayer()} is public and hands back the layer the item model is about
     * to fill, and {@code LayerRenderState#prepareQuadList()} is the live list it fills. Both hooks are the
     * only entry points -- {@code activeLayerCount} is only ever advanced by {@code newLayer()} and
     * {@code updateForTopItem} always calls {@code clear()} first -- so the captured lists exactly match the
     * layers the resolver just produced. Layers backed by a {@code SpecialModelRenderer} (shields, chests,
     * heads) have no quads and so draw nothing, which is also what the original's raw
     * {@code BakedModel#getQuads} draw did with them.
     */
    public static final class CapturingItemRenderState extends ItemStackRenderState {
        private final List<List<BakedQuad>> quadLists = new ArrayList<>();

        @Override
        public ItemStackRenderState.LayerRenderState newLayer() {
            ItemStackRenderState.LayerRenderState layer = super.newLayer();
            this.quadLists.add(layer.prepareQuadList());
            return layer;
        }

        @Override
        public void clear() {
            super.clear();
            this.quadLists.clear();
        }

        public List<List<BakedQuad>> quadLists() {
            return this.quadLists;
        }
    }
}
