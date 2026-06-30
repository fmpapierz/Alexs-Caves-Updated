package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;

public class EntityWidget extends BookWidget {

    @Expose
    @SerializedName("entity_id")
    private String entityId;
    @Expose
    private String nbt;
    @Expose
    private boolean sepia;
    @Expose
    @SerializedName("rot_x")
    private float rotX;
    @Expose
    @SerializedName("rot_y")
    private float rotY;
    @Expose
    @SerializedName("rot_z")
    private float rotZ;

    @Expose(serialize = false, deserialize = false)
    private Entity actualRenderEntity = null;

    public EntityWidget(int displayPage, String entityId, boolean sepia, String entityNBT, int x, int y, float scale) {
        this(displayPage, Type.ENTITY, entityId, sepia, entityNBT, x, y, scale);
    }

    public EntityWidget(int displayPage, Type type, String entityId, boolean sepia, String entityNBT, int x, int y, float scale) {
        super(displayPage, type, x, y, scale);
        this.entityId = entityId;
        this.sepia = sepia;
        this.nbt = entityNBT;
    }


    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (actualRenderEntity == null) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(entityId));
            if (type != null) {
                actualRenderEntity = type.create(Minecraft.getInstance().level, EntitySpawnReason.MOB_SUMMONED);
                if (actualRenderEntity instanceof LivingEntity living && nbt != null && !nbt.isEmpty()) {
                    try {
                        // TODO(26.2-render): TagParser.parseTag(String) removed and LivingEntity#readAdditionalSaveData now
                        // takes a ValueInput, not a CompoundTag. parseCompoundFully(nbt) gives the tag; wrap in a
                        // TagValueInput to apply it. Skipped for COMPILE-FIRST; entity renders with default state.
                        TagParser.parseCompoundFully(nbt);
                    } catch (CommandSyntaxException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }
        if (actualRenderEntity == null) {
            return;
        }
        float entityScale = 100.0F * getScale();
        float entityBBSize = Math.max(actualRenderEntity.getBbWidth(), actualRenderEntity.getBbHeight());
        if ((double) entityBBSize > 1.0D) {
            entityScale /= entityBBSize * 1.5F;
        }
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), 120);
        poseStack.scale(entityScale, entityScale, entityScale);
        poseStack.mulPose(Axis.XP.rotationDegrees(rotX));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotZ));
        renderEntityInSepia(actualRenderEntity, 0, partialTicks, poseStack, submitNodeCollector, 240);
        poseStack.popPose();
    }


    protected boolean isSepia() {
        return sepia;
    }


    // TODO(26.2-render): full entity-in-GUI draw rewrite required. In 26.2: MultiBufferSource removed (use
    // SubmitNodeCollector); EntityRenderDispatcher#render(...) replaced by extract render state + submit; LivingEntityRenderer
    // is now LivingEntityRenderer<T, S extends LivingEntityRenderState, M extends EntityModel<? super S>> and getModel()
    // returns that M (no raw EntityModel#young/riding/setupAnim(entity,...)/renderToBuffer); Lighting.setupForEntityInInventory
    // / setupFor3DItems removed; RenderSystem.runAsFancy gone. Reimplement by extracting the entity's render state, flipping
    // 180deg, applying the sepia flag on CustomBookEntityRenderer, and submitting through the dispatcher. Original logic in git.
    private void renderEntityInSepia(Entity entityIn, float yaw, float partialTicks, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, int packedLight) {
        // TODO(26.2-render): stubbed; see method note.
    }

}
