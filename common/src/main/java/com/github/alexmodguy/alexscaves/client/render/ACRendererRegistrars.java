package com.github.alexmodguy.alexscaves.client.render;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Loader-agnostic registrar callbacks for renderer registration. The vanilla
 * {@link net.minecraft.client.renderer.entity.EntityRenderers#register} /
 * {@link net.minecraft.client.renderer.blockentity.BlockEntityRenderers#register} methods are private in
 * vanilla; each loader exposes its own accessible entry point (NeoForge makes the vanilla methods public, Fabric
 * provides {@code EntityRendererRegistry} + an access-widened {@code BlockEntityRenderers.register}). So the shared
 * {@code ClientProxy.registerRenderers} in {@code :common} holds all the (type, provider) pairs and calls these
 * callbacks, which each loader supplies.
 */
public final class ACRendererRegistrars {

    private ACRendererRegistrars() {
    }

    @FunctionalInterface
    public interface Entities {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider);
    }

    @FunctionalInterface
    public interface BlockEntities {
        <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider);
    }
}
