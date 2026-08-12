package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ACBoatChestModel;
import com.github.alexmodguy.alexscaves.client.model.ACBoatModel;
import com.github.alexmodguy.alexscaves.client.model.PewenBoatModel;
import com.github.alexmodguy.alexscaves.client.model.ThornwoodBoatModel;
import com.github.alexmodguy.alexscaves.client.render.ACEntityRenderHelper;
import com.github.alexmodguy.alexscaves.citadel.client.model.AdvancedModelBox;
import com.github.alexmodguy.alexscaves.server.entity.util.AlexsCavesBoat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.boat.Boat;
import org.joml.Quaternionf;

import java.util.HashMap;

public class AlexsCavesBoatRenderer<T extends Boat & AlexsCavesBoat> extends EntityRenderer<T, EntityRenderState> {

    private final HashMap<AlexsCavesBoat.Type, Identifier> textureMap = new HashMap<>();
    private final HashMap<AlexsCavesBoat.Type, ACBoatModel> modelMap = new HashMap<>();

    private static final Identifier CHEST_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boat/chest.png");
    private static final ACBoatChestModel CHEST_MODEL = new ACBoatChestModel();

    private final boolean isChest;

    public AlexsCavesBoatRenderer(EntityRendererProvider.Context context, boolean isChest) {
        super(context);
        for (AlexsCavesBoat.Type type : AlexsCavesBoat.Type.values()) {
            textureMap.put(type, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/boat/" + type.getName() + "_boat.png"));
        }
        modelMap.put(AlexsCavesBoat.Type.PEWEN, new PewenBoatModel());
        modelMap.put(AlexsCavesBoat.Type.THORNWOOD, new ThornwoodBoatModel());
        this.isChest = isChest;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        Boat entity = ACEntityRenderHelper.source(state, Boat.class);
        if (!(entity instanceof AlexsCavesBoat acBoat)) {
            super.submit(state, poseStack, submitNodeCollector, camera);
            return;
        }
        float partialTicks = ACEntityRenderHelper.partialTick();
        AlexsCavesBoat.Type boatType = acBoat.getACBoatType();
        ACBoatModel model = modelMap.get(boatType);
        Identifier texture = textureMap.get(boatType);
        // The old packedLightIn: EntityRenderer#extractRenderState already stores getPackedLightCoords here.
        final int light = state.lightCoords;

        // yaw was passed in as entityYaw in the old render(); the render state does not carry it, so lerp
        // the entity's own body yaw (matches the value the render pipeline computed as entityYaw).
        float entityYaw = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        float f = (float) entity.getHurtTime() - partialTicks;
        float f1 = entity.getDamage() - partialTicks;
        if (f1 < 0.0F) {
            f1 = 0.0F;
        }

        if (f > 0.0F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(f) * f * f1 / 10.0F * (float) entity.getHurtDir()));
        }

        float f2 = entity.getBubbleAngle(partialTicks);
        if (!Mth.equal(f2, 0.0F)) {
            poseStack.mulPose((new Quaternionf()).setAngleAxis(entity.getBubbleAngle(partialTicks) * ((float) Math.PI / 180F), 1.0F, 0.0F, 1.0F));
        }

        poseStack.scale(-1.0F, -1.0F, 1.0F);
        if (isChest) {
            poseStack.pushPose();
            poseStack.translate(0.0F, -0.25F, 0.5F);
            ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(CHEST_TEXTURE), CHEST_MODEL,
                    light, OverlayTexture.NO_OVERLAY, -1);
            poseStack.popPose();
        }

        // setupAnim is declared on the concrete boat models (not on ACBoatModel), so dispatch on the concrete type.
        // It must run INSIDE the deferred geometry lambda: the per-type models are shared by every boat of that
        // type on screen, and submitCustomGeometry defers the draw, so posing here would let all of them draw
        // with the last boat's paddle animation.
        Runnable poseBoat = () -> {
            if (model instanceof PewenBoatModel pewen) {
                pewen.setupAnim(entity, partialTicks, 0.0F, -0.1F, 0.0F, 0.0F);
            } else if (model instanceof ThornwoodBoatModel thornwood) {
                thornwood.setupAnim(entity, partialTicks, 0.0F, -0.1F, 0.0F, 0.0F);
            }
        };

        ACEntityRenderHelper.submit(submitNodeCollector, poseStack, RenderTypes.entityCutout(texture), model,
                light, OverlayTexture.NO_OVERLAY, -1, poseBoat);

        if (!entity.isUnderWater()) {
            AdvancedModelBox waterMask = model.getWaterMask();
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.waterMask(), (p, vertexConsumer) -> {
                PoseStack ps = new PoseStack();
                // Copies pose, normal AND trustedNormals; a bare pose copy leaves an identity normal matrix.
                ps.last().set(p);
                waterMask.render(ps, vertexConsumer, light, OverlayTexture.NO_OVERLAY);
            });
        }
        poseStack.popPose();
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        Boat entity = ACEntityRenderHelper.source(state, Boat.class);
        if (entity instanceof AlexsCavesBoat acBoat) {
            return textureMap.get(acBoat.getACBoatType());
        }
        return textureMap.get(AlexsCavesBoat.Type.PEWEN);
    }
}
