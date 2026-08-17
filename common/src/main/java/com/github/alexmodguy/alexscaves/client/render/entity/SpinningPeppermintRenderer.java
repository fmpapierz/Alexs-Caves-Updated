package com.github.alexmodguy.alexscaves.client.render.entity;

import java.util.List;

import java.lang.reflect.Proxy;

import net.minecraft.client.resources.model.geometry.BakedQuad;

import net.minecraft.client.renderer.OrderedSubmitNodeCollector;

import com.mojang.blaze3d.vertex.QuadInstance;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;

import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.server.entity.item.SpinningPeppermintEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

public class SpinningPeppermintRenderer extends EntityRenderer<SpinningPeppermintEntity, EntityRenderState> {

    private final ItemModelResolver itemModelResolver;

    public SpinningPeppermintRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        SpinningPeppermintEntity entity = ACEntityRenderHelper.source(state, SpinningPeppermintEntity.class);
        // Leash and name tag are drawn by the base submit; every 1.21.1 original ended with super.render(...).
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (entity == null) {
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();

        // Original 1.21.1 transform math (git 9cf97b2) — preserved verbatim. Grows the peppermint in on
        // spawn/despawn, then either lays it straight (aligned to yaw/pitch with an idle sway and a spin about
        // Z) or tumbles it (perpendicular spin plus sinusoidal wobble), finally centering the baked item model.
        float ageInTicks = partialTicks + entity.tickCount;
        float despawnsIn = entity.getDespawnTime(partialTicks);
        float minAge = Math.min(1F, Math.min(ageInTicks, despawnsIn) / 10F);
        poseStack.pushPose();
        poseStack.scale(minAge, minAge, minAge);
        poseStack.translate(0.0D, 0.5D, 0.0D);
        if (entity.isStraight()) {
            poseStack.mulPose(Axis.YN.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) + 90.0F));
            poseStack.mulPose(Axis.ZN.rotationDegrees((float) (Mth.lerp(partialTicks, entity.xRotO, entity.getXRot()) + 5F * Math.sin(ageInTicks * 0.2F))));
            poseStack.mulPose(Axis.ZP.rotationDegrees(ageInTicks * -4.0F * entity.getSpinSpeed()));
            poseStack.translate(0.0D, 0.0D, -0.25);
        } else {
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.mulPose(Axis.ZP.rotationDegrees(ageInTicks * -4.0F * entity.getSpinSpeed()));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.sin(ageInTicks * 0.8F) * 8));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.cos(ageInTicks * 0.8F) * 8));
        }
        poseStack.translate(-0.5D, -0.5D, -0.5D);

        // 26.2 item-model submit path (replaces the removed BakedModel.getQuads / putBulkData draw). Resolve the
        // peppermint stack's model into an ItemStackRenderState and submit it as a GROUND-context item, matching
        // vanilla ItemEntityRenderer. The entity is a non-living Entity (an ItemOwner), so it is passed as the
        // owner and its id seeds the model resolve, mirroring ItemModelResolver.updateForNonLiving.
        ItemStackRenderState renderState = new ItemStackRenderState();
        this.itemModelResolver.updateForTopItem(renderState, entity.peppermintRenderStack, ItemDisplayContext.GROUND,
                entity.level(), entity, entity.getId());
        // The 1.21.1 primary pass drew with the red overlay UNCONDITIONALLY -- that constant red flash is what
        // makes a thrown peppermint read as hot, and the port had replaced it with NO_OVERLAY.
        int redOverlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(true));
        // The aura: 1.21.1 drew the SAME model a second time on ACRenderTypes.getPurpleWitch, flat white, same
        // pose, no extra scale. The wrapped collector adds that second draw per layer; the item itself still
        // submits normally through the delegate. Drawing on that type is also what ARMS the post effect -- its
        // OutputTarget calls ACPostTarget.PURPLE_WITCH.markUsed(), which is 26.2's replacement for the original's
        // PostEffectRegistry.renderEffectForNextTick.
        renderState.submit(poseStack, auraCollector(submitNodeCollector, state.lightCoords, redOverlay),
                state.lightCoords, redOverlay, state.outlineColor);

        poseStack.popPose();
    }

    /**
     * Wraps a collector so every item layer is ALSO re-emitted on {@link ACRenderTypes#getPurpleWitch} — the
     * 1.21.1 aura pass, which drew the same baked model a second time into AC's purple-witch buffer.
     *
     * <p>Interception happens at {@code submitItem} rather than on quads pulled out of the render state, because
     * {@code ItemStackRenderState.LayerRenderState#submit} pushes the pose and applies that layer's item and
     * local transforms before calling {@code submitItem}. The pose seen here is therefore the exact pose the item
     * draws at, and those transforms are unreachable from outside — they live in a private
     * {@code ModelRenderProperties}.</p>
     *
     * <p>A dynamic proxy for the same reason {@code ItemWidget}'s sepia collector is one: {@code
     * SubmitNodeCollector} is NOT the same interface on both loaders (Fabric's API adds {@code submitCustom}), so
     * a {@code :common} class implementing it compiles on one loader and dies with an abstract-method error on the
     * other. {@code order(int)} hands back the sub-interface, so its result is wrapped too.</p>
     *
     * <p>A layer drawn by a {@code SpecialModelRenderer} never reaches {@code submitItem} and so gets no aura —
     * exactly what the original's raw {@code BakedModel#getQuads} draw did with them. No peppermint stack is one.</p>
     */
    private static SubmitNodeCollector auraCollector(SubmitNodeCollector delegate, int lightCoords, int overlayCoords) {
        return (SubmitNodeCollector) newAuraProxy(delegate, SubmitNodeCollector.class, lightCoords, overlayCoords);
    }

    private static Object newAuraProxy(Object delegate, Class<?> asInterface, int lightCoords, int overlayCoords) {
        return Proxy.newProxyInstance(SpinningPeppermintRenderer.class.getClassLoader(), new Class<?>[]{asInterface},
                (proxy, method, args) -> {
                    Object result = method.invoke(delegate, args);
                    if ("submitItem".equals(method.getName()) && args != null && args.length == 8) {
                        @SuppressWarnings("unchecked")
                        List<BakedQuad> quads = (List<BakedQuad>) args[6];
                        submitAura((PoseStack) args[0], quads, (OrderedSubmitNodeCollector) delegate, lightCoords, overlayCoords);
                    }
                    // order(...) hands back a collector; keep the interception alive along that chain.
                    if (result != null && result != delegate && OrderedSubmitNodeCollector.class.isAssignableFrom(method.getReturnType())) {
                        return newAuraProxy(result, method.getReturnType(), lightCoords, overlayCoords);
                    }
                    return result;
                });
    }

    /**
     * One aura draw: flat white at full alpha with the entity's light and the red hurt overlay, i.e. the
     * original's {@code renderModel(..., 1F, 1F, 1F, lightIn, redOverlay, purpleWitch)}. The atlas comes off the
     * quads rather than being hard-coded to {@code LOCATION_BLOCKS} like the original, because 26.2 split item
     * textures onto their own atlas; one atlas per layer is guaranteed, so quad 0 speaks for all.
     */
    private static void submitAura(PoseStack poseStack, List<BakedQuad> quads, OrderedSubmitNodeCollector delegate,
                                   int lightCoords, int overlayCoords) {
        if (quads.isEmpty()) {
            return;
        }
        Identifier atlas = quads.get(0).materialInfo().sprite().atlasLocation();
        delegate.submitCustomGeometry(poseStack, ACRenderTypes.getPurpleWitch(atlas), (pose, vertexConsumer) -> {
            QuadInstance quadInstance = new QuadInstance();
            quadInstance.setColor(-1);
            quadInstance.setLightCoords(lightCoords);
            quadInstance.setOverlayCoords(overlayCoords);
            for (BakedQuad quad : quads) {
                vertexConsumer.putBakedQuad(pose, quad, quadInstance);
            }
        });
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
