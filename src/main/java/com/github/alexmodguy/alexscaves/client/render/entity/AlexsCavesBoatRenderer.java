package com.github.alexmodguy.alexscaves.client.render.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.ACBoatChestModel;
import com.github.alexmodguy.alexscaves.client.model.ACBoatModel;
import com.github.alexmodguy.alexscaves.client.model.PewenBoatModel;
import com.github.alexmodguy.alexscaves.client.model.ThornwoodBoatModel;
import com.github.alexmodguy.alexscaves.server.entity.util.AlexsCavesBoat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.vehicle.boat.Boat;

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
        // TODO(26.2-render): submit the boat (and chest) model + water mask.
        // Was: translate/rotate by yaw, apply hurt-rock + bubble-angle wobble, optionally render the
        // chest model, then the boat model from modelMap.get(entity.getACBoatType()) via
        // entityCutoutNoCull, plus the water mask. All entity-derived (hurt/damage/bubble/boat type) and
        // needs a custom render state + submit-pipeline reimplementation.
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public Identifier getTextureLocation(EntityRenderState state) {
        // TODO(26.2-render): pick texture from render state (was textureMap.get(entity.getACBoatType()))
        return textureMap.get(AlexsCavesBoat.Type.PEWEN);
    }
}
