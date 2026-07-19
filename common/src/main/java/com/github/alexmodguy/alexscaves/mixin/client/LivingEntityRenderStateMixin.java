package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSource;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds the {@link ACRenderStateSource} source-entity slot to vanilla {@code LivingEntityRenderState}. */
@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements ACRenderStateSource {

    @Unique
    private LivingEntity alexscaves$sourceEntity;

    @Override
    public LivingEntity ac_getSourceEntity() {
        return this.alexscaves$sourceEntity;
    }

    @Override
    public void ac_setSourceEntity(LivingEntity entity) {
        this.alexscaves$sourceEntity = entity;
    }

    @Unique
    private float alexscaves$sourcePartialTick;

    @Override
    public float ac_getSourcePartialTick() {
        return this.alexscaves$sourcePartialTick;
    }

    @Override
    public void ac_setSourcePartialTick(float partialTick) {
        this.alexscaves$sourcePartialTick = partialTick;
    }
}
