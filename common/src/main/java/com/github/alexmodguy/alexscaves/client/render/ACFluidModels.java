package com.github.alexmodguy.alexscaves.client.render;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;

/**
 * Sprite definitions for AC's fluids. 26.2 replaced the old per-loader still/flowing texture getters with
 * {@link FluidModel}, which vanilla only populates for water and lava — anything else falls back to the
 * missing-texture model unless a mod supplies one. NeoForge takes these via {@code RegisterFluidModelsEvent},
 * Fabric via {@code FluidRenderingRegistry}.
 */
public final class ACFluidModels {

    private ACFluidModels() {
    }

    public static final FluidModel.Unbaked ACID = of("acid_still", "acid_flowing");
    public static final FluidModel.Unbaked PURPLE_SODA = of("purple_soda_still", "purple_soda_flowing");

    // Both textures are authored pre-coloured, so there is no overlay sprite and no tint — the same shape
    // vanilla uses for lava. The null tint needs the cast: NeoForge adds a second 4-arg constructor taking its
    // own FluidTintSource, which makes a bare null ambiguous there.
    private static FluidModel.Unbaked of(String stillTexture, String flowingTexture) {
        return new FluidModel.Unbaked(material(stillTexture), material(flowingTexture), null, (BlockTintSource) null);
    }

    private static Material material(String texture) {
        return new Material(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "block/" + texture));
    }
}
