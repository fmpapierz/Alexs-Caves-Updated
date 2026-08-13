package com.github.alexmodguy.alexscaves.client.gui.book.widget;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.render.ACNestedEntityRenderer;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.entity.CustomBookEntityRenderer;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.core.registries.BuiltInRegistries;

import javax.annotation.Nullable;

public class EntityWidget extends BookWidget {

    /**
     * The packed light every book entity draw used pre-26.2 (full block light, no sky). Kept verbatim rather
     * than swapped for {@code LightCoordsUtil.FULL_BRIGHT}: the two are not the same value and the sepia look
     * was tuned against this one.
     */
    private static final int BOOK_LIGHT = 240;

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

    /** See {@link #camera()}. Built on demand so nothing is allocated before a book page actually draws. */
    @Nullable
    private static CameraRenderState fallbackCamera;

    public EntityWidget(int displayPage, String entityId, boolean sepia, String entityNBT, int x, int y, float scale) {
        this(displayPage, Type.ENTITY, entityId, sepia, entityNBT, x, y, scale);
    }

    public EntityWidget(int displayPage, Type type, String entityId, boolean sepia, String entityNBT, int x, int y, float scale) {
        super(displayPage, type, x, y, scale);
        this.entityId = entityId;
        this.sepia = sepia;
        this.nbt = entityNBT;
    }


    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTicks, boolean onFlippingPage) {
        if (actualRenderEntity == null) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(entityId));
            if (type != null) {
                actualRenderEntity = type.create(Minecraft.getInstance().level, EntitySpawnReason.MOB_SUMMONED);
                if (actualRenderEntity != null) {
                    // 26.2: Entity#getId() THROWS while the id is still its default 0, and every living
                    // renderer's extract pass reaches it (ItemModelResolver#updateForLiving uses it as the
                    // held item's model seed). This entity is built for display and never added to a level, so
                    // it is never assigned an id and every frame would throw. Nothing looks it up by id, so any
                    // stable non-zero value serves; derive it from the widget so it does not change per frame.
                    // HologramProjectorBlockRenderer hit and documented exactly the same thing.
                    int seed = entityId.hashCode();
                    actualRenderEntity.setId(seed == 0 ? 1 : seed);
                    if (actualRenderEntity instanceof LivingEntity living && nbt != null && !nbt.isEmpty()) {
                        applyNbt(living, nbt);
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
        renderEntityInSepia(actualRenderEntity, partialTicks, poseStack, submitNodeCollector, BOOK_LIGHT);
        poseStack.popPose();
    }


    protected boolean isSepia() {
        return sepia;
    }

    /**
     * Applies the widget's NBT snippet to the freshly built display entity.
     *
     * <p>Both halves of the 1.21.1 one-liner moved in 26.2. {@code TagParser.parseTag(String)} is now
     * {@code parseCompoundFully(String)}, and entity IO runs through the {@code ValueInput} API rather than a
     * {@code CompoundTag} — {@code readAdditionalSaveData(ValueInput)} is {@code protected abstract} on vanilla
     * {@code Entity}, so unlike the NeoForge-only 1.21.1 code this cannot call it at all. {@link Entity#load} is
     * the public entry point that ends in the same {@code readAdditionalSaveData}; every field it reads on the
     * way (Pos, Rotation, Motion, …) defaults cleanly when absent, which a partial widget tag always is.</p>
     */
    private static void applyNbt(LivingEntity living, String nbt) {
        CompoundTag tag;
        try {
            tag = TagParser.parseCompoundFully(nbt);
        } catch (CommandSyntaxException e) {
            throw new RuntimeException(e);
        }
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(living.problemPath(), AlexsCaves.LOGGER)) {
            living.load(TagValueInput.create(reporter, living.registryAccess(), tag));
        }
    }

    /**
     * Draws the display entity onto the page, in sepia when the widget asks for it.
     *
     * <p>26.2 split entity rendering into extract-then-submit, so the 1.21.1 {@code manager.render(entity, …)}
     * becomes {@code extractEntity} followed by {@code dispatcher.submit}. The two branches of the original
     * survive unchanged in intent:</p>
     * <ul>
     *   <li>A {@link CustomBookEntityRenderer} is driven through the dispatcher exactly as before, with its
     *       sepia flag raised around the submit — the flag is read synchronously inside {@code submit} (it
     *       selects {@link ACRenderTypes#getBookWidget}), so lowering it immediately afterwards is safe.</li>
     *   <li>Anything else with a {@link LivingEntityRenderer} gets its bare model drawn with the book render
     *       type, which is what the original's fallback branch did with {@code model.renderToBuffer}.</li>
     * </ul>
     *
     * <p>The 1.21.1 {@code RenderSystem.runAsFancy} wrapper and the {@code getMainRenderTarget().bindWrite}
     * afterwards are both gone: there is no fancy/fast graphics split left to force, and the book now draws
     * into the picture-in-picture target, so re-binding the main target mid-pass would be actively wrong.</p>
     */
    private void renderEntityInSepia(Entity entityIn, float partialTicks, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, int packedLight) {
        if (!(entityIn instanceof LivingEntity)) {
            return;
        }
        EntityRenderDispatcher manager = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<?, ?> render = manager.getRenderer(entityIn);
        if (render instanceof CustomBookEntityRenderer customBookEntityRenderer) {
            EntityRenderState state = extractForBook(manager, entityIn, partialTicks, packedLight);
            matrixStack.mulPose(Axis.YP.rotationDegrees(180));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(180));
            if (sepia) {
                customBookEntityRenderer.setSepiaFlag(true);
            }
            try {
                manager.submit(state, camera(), 0.0D, 0.0D, 0.0D, matrixStack, submitNodeCollector);
            } finally {
                if (sepia) {
                    customBookEntityRenderer.setSepiaFlag(false);
                }
            }
        } else if (render instanceof LivingEntityRenderer<?, ?, ?> renderer) {
            Model<?> model = renderer.getModel();
            if (model == null) {
                return;
            }
            // A LivingEntityRenderer's state is always a LivingEntityRenderState (that is its S bound), but
            // narrow it rather than cast blind: getTextureLocation and the pose fields both need it.
            if (!(extractForBook(manager, entityIn, partialTicks, packedLight) instanceof LivingEntityRenderState livingState)) {
                return;
            }
            // The original posed the model by hand with setupAnim(living, 0, 0, 1, 0, 0): a neutral stance, no
            // walk cycle, no head turn. 26.2 poses from the render state instead, so the same stance is
            // expressed by zeroing the state's animation inputs before the model reads them.
            livingState.ageInTicks = 1.0F;
            livingState.walkAnimationPos = 0.0F;
            livingState.walkAnimationSpeed = 0.0F;
            livingState.bodyRot = 0.0F;
            livingState.yRot = 0.0F;
            livingState.xRot = 0.0F;
            matrixStack.pushPose();
            // livingState.scale is the entity's own getScale(), which is what the original applied here.
            matrixStack.scale(livingState.scale, livingState.scale, livingState.scale);
            // submitEntityModel, not submitModel: an AC model is a Citadel model whose vanilla root is empty,
            // so submitModel compiles and draws nothing. It also defers setupAnim to draw time, which is why
            // the state above must not be touched after this point.
            ACNestedEntityRenderer.submitEntityModel(submitNodeCollector, matrixStack, model, livingState,
                    ACRenderTypes.getBookWidget(textureFor(renderer, livingState), sepia),
                    packedLight, OverlayTexture.NO_OVERLAY, -1, null, null);
            matrixStack.popPose();
        }
    }

    /**
     * Extracts a render state for the display entity and scrubs everything the book has no business drawing.
     * The 1.21.1 call passed a fixed packed light and rendered nothing but the mob; in 26.2 the light, the name
     * tag, the shadow and the fire overlay all ride on the state, so they are set here instead.
     */
    private static EntityRenderState extractForBook(EntityRenderDispatcher manager, Entity entity, float partialTicks, int packedLight) {
        EntityRenderState state = manager.extractEntity(entity, partialTicks);
        state.lightCoords = packedLight;
        state.outlineColor = EntityRenderState.NO_OUTLINE;
        state.nameTag = null;
        state.scoreText = null;
        state.displayFireAnimation = false;
        state.shadowRadius = 0.0F;
        state.shadowPieces.clear();
        state.leashStates = null;
        // The book positions the entity itself; the dispatcher would otherwise offset it again.
        state.passengerOffset = null;
        return state;
    }

    // The cast is unchecked but sound: the state came from the same dispatcher lookup that produced this
    // renderer, so it is exactly the S that getTextureLocation expects.
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Identifier textureFor(LivingEntityRenderer<?, ?, ?> renderer, LivingEntityRenderState state) {
        return ((LivingEntityRenderer) renderer).getTextureLocation(state);
    }

    /**
     * {@code EntityRenderDispatcher#submit} needs a {@link CameraRenderState}, which vanilla only ever hands to
     * {@code EntityRenderer#submit} during the level pass. {@code EntityRenderDispatcherCameraMixin} captures
     * that one for AC's nested draws and it is still the current frame's camera by the time the GUI is built,
     * which is what the 1.21.1 book got implicitly. A neutral state stands in for the frame where the level
     * pass submitted no entity at all, so the book can never draw with a null camera.
     */
    private static CameraRenderState camera() {
        CameraRenderState camera = ACNestedEntityRenderer.currentCamera();
        if (camera != null) {
            return camera;
        }
        if (fallbackCamera == null) {
            fallbackCamera = new CameraRenderState();
        }
        return fallbackCamera;
    }

}
