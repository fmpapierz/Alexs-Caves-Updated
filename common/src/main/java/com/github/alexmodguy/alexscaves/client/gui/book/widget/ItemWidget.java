package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.google.gson.annotations.Expose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.registries.BuiltInRegistries;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.List;

public class ItemWidget extends BookWidget {

    @Expose
    private String item;
    @Expose
    private String nbt;
    @Expose
    private boolean sepia;

    @Expose(serialize = false, deserialize = false)
    private ItemStack actualItem = ItemStack.EMPTY;

    public ItemWidget(int displayPage, String item, String nbt, boolean sepia, int x, int y, float scale) {
        super(displayPage, Type.ITEM, x, y, scale);
        this.item = item;
        this.nbt = nbt;
        this.sepia = sepia;
    }

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (actualItem == null && item != null) {
            actualItem = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)));
            if (nbt != null && !nbt.isEmpty()) {
                CompoundTag parsedTag = null;
                try {
                    parsedTag = TagParser.parseCompoundFully(nbt);
                } catch (CommandSyntaxException e) {
                    e.printStackTrace();
                }
                if (parsedTag != null) {
                    final CompoundTag finalTag = parsedTag;
                    CustomData.update(DataComponents.CUSTOM_DATA, actualItem, existingTag -> {
                        existingTag.merge(finalTag);
                    });
                }
            }
        }
        float scale = 16.0F * getScale();

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), 0);
        poseStack.translate(0, 0, 50);
        renderItem(actualItem, poseStack, submitNodeCollector, sepia, scale);
        poseStack.popPose();

    }

    /**
     * Draws one item on the page. 26.2 replaced {@code ItemRenderer#render(stack, GUI, …, BakedModel)} with
     * {@code ItemModelResolver} → {@link ItemStackRenderState}: the resolver turns the stack into per-layer quad
     * lists plus their GUI display transform, and the state submits itself into the collector — the same route
     * {@code MagneticWeaponRenderer} and the altar block renderer already take. The outer transforms (the plain
     * 180° flip, and sepia's mirror) are the 1.21.1 ones unchanged, as is the packed light: 240, block 15 /
     * sky 0, which is what this book always passed and not {@code LightCoordsUtil.FULL_BRIGHT}.
     *
     * <p>The original's {@code CaveBookScreen.fixLighting()} call is dropped: draws are deferred to the end of
     * the book's picture-in-picture pass, so lighting can only be chosen once for the whole pass (see
     * {@code ACBookRenderer}), never per item.</p>
     *
     * <p><b>Sepia.</b> Pre-26.2 this re-emitted the model's quads by hand onto
     * {@code ACRenderTypes.getBookWidget(LOCATION_BLOCKS, true)}. That still has to happen — the whole book is
     * sepia — but {@code ItemStackRenderState} picks the render type per quad from
     * {@code materialInfo().itemRenderType()} and offers no hook to override it, and the per-layer GUI transform
     * it applies is private, so the quads cannot simply be pulled out and drawn separately (the
     * {@code CapturingItemRenderState} trick in {@code ConversionCrucibleBlockRenderer} loses exactly that
     * transform). So the swap happens one level down instead: the state submits into
     * {@link SepiaItemCollector}, which intercepts {@code submitItem} — already posed, one call per layer — and
     * re-emits its quads as custom geometry on the sepia render type. The atlas comes off the quads rather than
     * being hard-coded to {@code LOCATION_BLOCKS}, because 26.2 gave items their own atlas.</p>
     */
    public static void renderItem(ItemStack itemStack, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, boolean sepia, float scale) {
        if (itemStack == null || itemStack.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        try {
            Minecraft minecraft = Minecraft.getInstance();
            ItemStackRenderState renderState = new ItemStackRenderState();
            minecraft.getItemModelResolver().updateForTopItem(renderState, itemStack, ItemDisplayContext.GUI, minecraft.level, null, 0);
            poseStack.scale(scale, scale, scale);
            if (!sepia) {
                poseStack.mulPose(Axis.YP.rotationDegrees(180F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
            } else {
                poseStack.mulPose(Axis.ZN.rotationDegrees(180F));
                poseStack.scale(-1F, 1F, 1F);
            }
            renderState.submit(poseStack, sepia ? new SepiaItemCollector(submitNodeCollector) : submitNodeCollector,
                    240, OverlayTexture.NO_OVERLAY, 0);
        } catch (Exception e) {
            e.printStackTrace();
        }
        poseStack.popPose();
    }

    /**
     * A {@link SubmitNodeCollector} that redirects item quads onto the cave book's sepia render type and passes
     * everything else straight through. Only {@code submitItem} is interesting; the rest of the interface is
     * delegation, because a layer backed by a {@code SpecialModelRenderer} does not go through {@code submitItem}
     * at all — it submits models and custom geometry with render types of its own choosing.
     *
     * <p>That last part is a real gap, and it is the one thing the 1.21.1 code could do that this cannot: it set
     * {@code ACItemstackRenderer.sepiaFlag}, and the ISTER then picked sepia render types for its own models.
     * The 26.2 replacement ({@code ACItemstackRenderer} / {@code ACSpecialItemRenderer}) has no such flag, and a
     * {@code RenderType} does not expose its texture, so the type cannot be re-derived from the outside. Items
     * with a special renderer therefore draw in full colour in the book. No item widget in the book's JSON is
     * one — they are all plain blocks and items — so this only reaches a {@code crafting_recipe} widget whose
     * result is, say, the raygun or a shield. Fixing it means adding a sepia flag to {@code ACItemstackRenderer},
     * which is outside this file.</p>
     */
    private static final class SepiaItemCollector implements SubmitNodeCollector {

        private static final int WHITE = -1;

        private final OrderedSubmitNodeCollector delegate;
        /** Null once {@link #order} has already been applied: {@code order} lives on the sub-interface only. */
        @Nullable
        private final SubmitNodeCollector orderable;

        private SepiaItemCollector(SubmitNodeCollector delegate) {
            this.delegate = delegate;
            this.orderable = delegate;
        }

        private SepiaItemCollector(OrderedSubmitNodeCollector delegate) {
            this.delegate = delegate;
            this.orderable = null;
        }

        @Override
        public void submitItem(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords, int overlayCoords,
                               int outlineColor, int[] tintLayers, List<BakedQuad> quads, ItemStackRenderState.FoilType foilType) {
            if (quads.isEmpty()) {
                return;
            }
            // One atlas per layer is guaranteed (CuboidItemModelWrapper#validateAtlasUsage), so quad 0 speaks for all.
            Identifier atlas = quads.get(0).materialInfo().sprite().atlasLocation();
            this.delegate.submitCustomGeometry(poseStack, ACRenderTypes.getBookWidget(atlas, true), (pose, vertexConsumer) -> {
                QuadInstance quadInstance = new QuadInstance();
                // Flat white and no tint layers, exactly as the pre-26.2 sepia path did (it drew the quads with
                // readExistingColor = false and colour 1,1,1,1); the sepia shader supplies the colour.
                quadInstance.setColor(WHITE);
                quadInstance.setLightCoords(lightCoords);
                quadInstance.setOverlayCoords(overlayCoords);
                for (BakedQuad quad : quads) {
                    vertexConsumer.putBakedQuad(pose, quad, quadInstance);
                }
            });
        }

        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return this.orderable == null ? this : new SepiaItemCollector(this.orderable.order(order));
        }

        @Override
        public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
            this.delegate.submitShadow(poseStack, radius, pieces);
        }

        @Override
        public void submitNameTag(PoseStack poseStack, @Nullable Vec3 nameTagAttachment, int offset, Component name,
                                  boolean seeThrough, int lightCoords, CameraRenderState camera) {
            this.delegate.submitNameTag(poseStack, nameTagAttachment, offset, name, seeThrough, lightCoords, camera);
        }

        @Override
        public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
                               Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor) {
            this.delegate.submitText(poseStack, x, y, string, dropShadow, displayMode, lightCoords, color, backgroundColor, outlineColor);
        }

        @Override
        public void submitFlame(PoseStack poseStack, EntityRenderState renderState, Quaternionf rotation) {
            this.delegate.submitFlame(poseStack, renderState, rotation);
        }

        @Override
        public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leashState) {
            this.delegate.submitLeash(poseStack, leashState);
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int lightCoords,
                                    int overlayCoords, int tintedColor, @Nullable TextureAtlasSprite sprite, int outlineColor,
                                    ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
            this.delegate.submitModel(model, state, poseStack, renderType, lightCoords, overlayCoords, tintedColor, sprite, outlineColor, crumblingOverlay);
        }

        @Override
        public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockRenderState, int outlineColor) {
            this.delegate.submitMovingBlock(poseStack, movingBlockRenderState, outlineColor);
        }

        @Override
        public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> parts, int[] tintLayers,
                                     int lightCoords, int overlayCoords, int outlineColor) {
            this.delegate.submitBlockModel(poseStack, renderType, parts, tintLayers, lightCoords, overlayCoords, outlineColor);
        }

        @Override
        public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress) {
            this.delegate.submitBreakingBlockModel(poseStack, parts, progress);
        }

        @Override
        public void submitShapeOutline(PoseStack poseStack, VoxelShape shape, RenderType renderType, int color, float width, boolean afterTerrain) {
            this.delegate.submitShapeOutline(poseStack, shape, renderType, color, width, afterTerrain);
        }

        @Override
        public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer customGeometryRenderer) {
            this.delegate.submitCustomGeometry(poseStack, renderType, customGeometryRenderer);
        }

        @Override
        public void submitQuadParticleGroup(QuadParticleRenderState particles) {
            this.delegate.submitQuadParticleGroup(particles);
        }

        @Override
        public void submitGizmoPrimitives(DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean onTop) {
            this.delegate.submitGizmoPrimitives(group, camera, onTop);
        }
    }
}
