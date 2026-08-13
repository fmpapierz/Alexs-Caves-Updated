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
import java.lang.reflect.Proxy;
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
            // NOTE(26.2-render): SepiaItemCollector cannot sepia-tint a layer drawn by a SpecialModelRenderer
            // (the old ACItemstackRenderer.sepiaFlag is gone and a RenderType hides its texture) — those draw in
            // full colour. No item widget in the book's JSON is one; see the collector's javadoc.
            renderState.submit(poseStack, sepia ? sepiaCollector(submitNodeCollector) : submitNodeCollector,
                    240, OverlayTexture.NO_OVERLAY, 0);
        } catch (Exception e) {
            e.printStackTrace();
        }
        poseStack.popPose();
    }

    /**
     * Wraps a collector so that item quads land on the cave book's sepia render type and everything else passes
     * straight through.
     *
     * <p>Written as a dynamic proxy rather than a class implementing {@code SubmitNodeCollector}, because that
     * interface is NOT the same on both loaders: Fabric's API adds {@code submitCustom(SubmitRenderPhase, T)} to
     * it, so any {@code :common} class implementing it compiles on NeoForge and fails on Fabric with an
     * abstract-method error. A proxy implements whatever the interface happens to declare at runtime, on either
     * loader, and needs no per-loader source.</p>
     *
     * <p>{@code order(int)} returns the sub-interface, so its result is wrapped too — otherwise an
     * {@code order(n).submitItem(...)} chain would slip past the interception and draw in full colour.</p>
     */
    private static SubmitNodeCollector sepiaCollector(SubmitNodeCollector delegate) {
        return (SubmitNodeCollector) newSepiaProxy(delegate, SubmitNodeCollector.class);
    }

    private static Object newSepiaProxy(Object delegate, Class<?> asInterface) {
        return Proxy.newProxyInstance(ItemWidget.class.getClassLoader(), new Class<?>[]{asInterface}, (proxy, method, args) -> {
            if ("submitItem".equals(method.getName()) && args != null && args.length == 8) {
                submitSepiaItem((PoseStack) args[0], (int) args[2], (int) args[3], (List<BakedQuad>) args[6], delegate);
                return null;
            }
            Object result = method.invoke(delegate, args);
            // order(...) hands back a collector; keep the interception alive along that chain.
            if (result != null && result != delegate && OrderedSubmitNodeCollector.class.isAssignableFrom(method.getReturnType())) {
                return newSepiaProxy(result, method.getReturnType());
            }
            return result;
        });
    }

    private static void submitSepiaItem(PoseStack poseStack, int lightCoords, int overlayCoords, List<BakedQuad> quads, Object delegate) {
        if (quads.isEmpty()) {
            return;
        }
        // One atlas per layer is guaranteed (CuboidItemModelWrapper#validateAtlasUsage), so quad 0 speaks for all.
        Identifier atlas = quads.get(0).materialInfo().sprite().atlasLocation();
        ((OrderedSubmitNodeCollector) delegate).submitCustomGeometry(poseStack, ACRenderTypes.getBookWidget(atlas, true), (pose, vertexConsumer) -> {
            QuadInstance quadInstance = new QuadInstance();
            // Flat white and no tint layers, exactly as the pre-26.2 sepia path did (it drew the quads with
            // readExistingColor = false and colour 1,1,1,1); the sepia shader supplies the colour.
            quadInstance.setColor(-1);
            quadInstance.setLightCoords(lightCoords);
            quadInstance.setOverlayCoords(overlayCoords);
            for (BakedQuad quad : quads) {
                vertexConsumer.putBakedQuad(pose, quad, quadInstance);
            }
        });
    }
}
