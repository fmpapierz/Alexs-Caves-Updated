package com.github.alexmodguy.alexscaves.client.render.misc;

import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.CaveMapItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

public class CaveMapRenderHelper {

    /**
     * True when the first-person hand renderer should draw this stack as a cave map rather than as an ordinary item.
     * Only a finished map is drawn this way; an unfilled or still-scanning one keeps its flat item model.
     */
    public static boolean shouldRenderAsCaveMap(ItemStack stack) {
        return stack.is(ACItemRegistry.CAVE_MAP.get()) && CaveMapItem.isFilled(stack) && !CaveMapItem.isLoading(stack);
    }

    /**
     * First-person entry point, mirroring how vanilla's ItemInHandRenderer picks between a two-handed and a one-handed
     * map. A {@code minecraft:special} model renderer never learns its ItemDisplayContext, so this has to be driven
     * from the hand renderer on each loader instead of from the item model.
     */
    public static void renderFirstPersonCaveMap(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light,
                                                InteractionHand hand, ItemStack stack, float partialTick,
                                                float inverseArmHeight, float attackValue) {
        Minecraft minecraft = Minecraft.getInstance();
        AbstractClientPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        boolean mainHand = hand == InteractionHand.MAIN_HAND;
        HumanoidArm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        poseStack.pushPose();
        if (mainHand && player.getItemInHand(InteractionHand.OFF_HAND).isEmpty()) {
            renderTwoHandedCaveMap(poseStack, submitNodeCollector, light, partialTick, inverseArmHeight, attackValue, stack);
        } else {
            renderOneHandedCaveMap(poseStack, submitNodeCollector, light, inverseArmHeight, arm, attackValue, stack);
        }
        poseStack.popPose();
    }

    public static void renderOneHandedCaveMap(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight, float animation1, HumanoidArm arm, float animation2, ItemStack caveMapItem) {
        float f = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float scale = 2.0F;
        poseStack.translate(f * 0.125F, -0.125F, 0.0F);
        if (Minecraft.getInstance().player != null && !Minecraft.getInstance().player.isInvisible()) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(f * 10.0F));
            poseStack.translate(0F, 0F, 0.5F);
            poseStack.scale(scale, scale, scale);
            renderPlayerArm(poseStack, submitNodeCollector, packedLight, animation1, animation2, arm);
            poseStack.popPose();
        }
        poseStack.pushPose();
        poseStack.translate(f * 0.51F, -0.08F + animation1 * -1.2F, -0.75F);
        float f1 = Mth.sqrt(animation2);
        float f2 = Mth.sin(f1 * (float) Math.PI);
        float f3 = 0.25F;
        float f4 = 0.4F * Mth.sin(f1 * ((float) Math.PI * 2F));
        float f5 = -0.3F * Mth.sin(animation2 * (float) Math.PI);
        poseStack.translate(f * f3, f4 - 0.3F * f2, f5);
        poseStack.mulPose(Axis.XP.rotationDegrees(f2 * -45.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(f * f2 * -30.0F));
        poseStack.scale(scale, scale, scale);
        renderCaveMap(poseStack, submitNodeCollector, packedLight, caveMapItem, false);
        poseStack.popPose();
    }

    public static void renderCaveMap(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, ItemStack caveMapItem, boolean doubleSided) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.scale(0.38F, 0.38F, 0.38F);
        poseStack.translate(-0.5F, -0.5F, 0.0F);
        poseStack.scale(0.0078125F, 0.0078125F, 0.0078125F);
        //1.21.1 submitted this parchment quad UNCONDITIONALLY - its boolean only picked NO_CULL vs CULL on
        //ACRenderTypes.getCaveMapBackground, never whether the quad existed. Vanilla 26.2 does the same for a filled
        //map (ItemInHandRenderer#renderMap). Without it the alpha-ramped raster blends straight onto the world, which
        //is what made the held map look washed out. RenderPipelines.TEXT culls, so NO_CULL is reproduced by appending
        //the mirrored winding rather than registering a second pipeline.
        submitNodeCollector.order(CaveMapRenderer.ORDER_BACKGROUND)
                .submitCustomGeometry(poseStack, RenderTypes.text(CaveMapRenderer.MAP_BACKGROUND), (pose, buffer) -> {
                    buffer.addVertex(pose, -7.0F, 135.0F, 0.0F).setColor(-1).setUv(0.0F, 1.0F).setLight(light);
                    buffer.addVertex(pose, 135.0F, 135.0F, 0.0F).setColor(-1).setUv(1.0F, 1.0F).setLight(light);
                    buffer.addVertex(pose, 135.0F, -7.0F, 0.0F).setColor(-1).setUv(1.0F, 0.0F).setLight(light);
                    buffer.addVertex(pose, -7.0F, -7.0F, 0.0F).setColor(-1).setUv(0.0F, 0.0F).setLight(light);
                    if (doubleSided) {
                        buffer.addVertex(pose, -7.0F, -7.0F, 0.0F).setColor(-1).setUv(0.0F, 0.0F).setLight(light);
                        buffer.addVertex(pose, 135.0F, -7.0F, 0.0F).setColor(-1).setUv(1.0F, 0.0F).setLight(light);
                        buffer.addVertex(pose, 135.0F, 135.0F, 0.0F).setColor(-1).setUv(1.0F, 1.0F).setLight(light);
                        buffer.addVertex(pose, -7.0F, 135.0F, 0.0F).setColor(-1).setUv(0.0F, 1.0F).setLight(light);
                    }
                });
        CaveMapRenderer.getMapFor(caveMapItem, true).render(poseStack, submitNodeCollector, caveMapItem, false, light);
    }

    public static void renderTwoHandedCaveMap(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight, float partialTick, float animation1, float animation2, ItemStack caveMapItem) {
        float f = Mth.sqrt(animation2);
        float f1 = -0.2F * Mth.sin(animation2 * (float) Math.PI);
        float f2 = -0.4F * Mth.sin(f * (float) Math.PI);
        float xRot = Minecraft.getInstance().player == null ? 0.0F : Mth.lerp(partialTick, Minecraft.getInstance().player.xRotO, Minecraft.getInstance().player.getXRot());
        poseStack.translate(0.0F, -f1 / 2.0F, f2);
        float f3 = calculateMapTilt(xRot);
        poseStack.translate(0.0F, 0.04F + animation1 * -1.2F + f3 * -0.5F, -0.72F);
        poseStack.mulPose(Axis.XP.rotationDegrees(f3 * -85.0F));
        if (Minecraft.getInstance().player != null && !Minecraft.getInstance().player.isInvisible()) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            renderMapHand(poseStack, submitNodeCollector, packedLight, HumanoidArm.RIGHT);
            renderMapHand(poseStack, submitNodeCollector, packedLight, HumanoidArm.LEFT);
            poseStack.popPose();
        }

        float f4 = Mth.sin(f * (float) Math.PI);
        poseStack.mulPose(Axis.XP.rotationDegrees(f4 * 20.0F));
        poseStack.scale(2.0F, 2.0F, 2.0F);
        renderCaveMap(poseStack, submitNodeCollector, packedLight, caveMapItem, false);
    }

    private static void renderMapHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i, HumanoidArm humanoidArm) {
        poseStack.pushPose();
        float f = humanoidArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(92.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(f * -41.0F));
        poseStack.translate(f * 0.3F, -1.1F, 0.45F);
        submitHand(poseStack, submitNodeCollector, i, humanoidArm);
        poseStack.popPose();
    }

    /**
     * 26.2 renders first-person hands through AvatarRenderer#renderRightHand/renderLeftHand on the submit pipeline,
     * replacing 1.21.1's PlayerRenderer + MultiBufferSource + RenderSystem.setShaderTexture path.
     */
    private static void submitHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, HumanoidArm arm) {
        Minecraft minecraft = Minecraft.getInstance();
        AbstractClientPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        AvatarRenderer<AbstractClientPlayer> avatarRenderer = minecraft.getEntityRenderDispatcher().getPlayerRenderer(player);
        Identifier skinTexture = player.getSkin().body().texturePath();
        if (arm == HumanoidArm.RIGHT) {
            avatarRenderer.renderRightHand(poseStack, submitNodeCollector, light, skinTexture, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        } else {
            avatarRenderer.renderLeftHand(poseStack, submitNodeCollector, light, skinTexture, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
        }
    }

    private static void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i, float animation1, float animation2, HumanoidArm humanoidArm) {
        boolean flag = humanoidArm != HumanoidArm.LEFT;
        float f = flag ? 1.0F : -1.0F;
        float f1 = Mth.sqrt(animation2);
        float f2 = -0.3F * Mth.sin(f1 * (float)Math.PI);
        float f3 = 0.4F * Mth.sin(f1 * ((float)Math.PI * 2F));
        float f4 = -0.4F * Mth.sin(animation2 * (float)Math.PI);
        poseStack.translate(f * (f2 + 0.64000005F), f3 + -0.6F + animation1 * -0.6F, f4 + -0.71999997F);
        poseStack.mulPose(Axis.YP.rotationDegrees(f * 45.0F));
        float f5 = Mth.sin(animation2 * animation2 * (float)Math.PI);
        float f6 = Mth.sin(f1 * (float)Math.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(f * f6 * 70.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(f * f5 * -20.0F));
        poseStack.translate(f * -1.0F, 3.6F, 3.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(f * 120.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(f * -135.0F));
        poseStack.translate(f * 5.6F, 0.0F, 0.0F);
        submitHand(poseStack, submitNodeCollector, i, humanoidArm);
    }

    private static float calculateMapTilt(float pitch) {
        float f = 1.0F - pitch / 45.0F + 0.1F;
        f = Mth.clamp(f, 0.0F, 1.0F);
        return -Mth.cos(f * (float)Math.PI) * 0.5F + 0.5F;
    }

}
