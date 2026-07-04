package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.entity.item.GumballEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class GumballRenderer extends EntityRenderer<GumballEntity, EntityRenderState> {
    private static final Identifier TEXTURE_0 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_0.png");
    private static final Identifier TEXTURE_1 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_1.png");
    private static final Identifier TEXTURE_2 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_2.png");
    private static final Identifier TEXTURE_3 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_3.png");
    private static final Identifier TEXTURE_4 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_4.png");
    private static final Identifier TEXTURE_5 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_5.png");
    private static final Identifier TEXTURE_6 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_6.png");
    private static final Identifier TEXTURE_7 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_7.png");
    private static final Identifier TEXTURE_8 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_8.png");
    private static final Identifier TEXTURE_9 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_9.png");
    private static final Identifier TEXTURE_10 = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_10.png");
    private static final Identifier TEXTURE_EXPLODING = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/gumball/gumball_exploding.png");

    public GumballRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // TODO(26.2-render): old render() built a camera-facing billboard quad (entity color texture + optional exploding
        // emissive overlay pulsing when bounces >= max). Reimplement via SubmitNodeCollector using a custom render state
        // carrying color/explodeProgress/bounces; quads were authored with the vertex() helper below.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void vertex(VertexConsumer vertexConsumer, Matrix4f matrix4f, Matrix3f matrix3f, int p_253829_, float x, int y, int u, int v, float alpha) {
        Vector3f vector3f = new Vector3f(0.0F, 1.0F, 0.0F);
        vector3f.mul(matrix3f);
        vertexConsumer.addVertex(matrix4f, x - 0.5F, (float)y - 0.25F, 0.0F).setColor(1F, 1F, 1F, alpha).setUv((float)u, (float)v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(p_253829_).setNormal(vector3f.x, vector3f.y, vector3f.z);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        // TODO(26.2-render): pick gumball texture (0..10) from render state color; default 0 for now
        return TEXTURE_0;
    }
}
