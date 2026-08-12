package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.ACRenderStateSourceEntity;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds the {@link ACRenderStateSourceEntity} source-entity slot to vanilla {@code EntityRenderState}. */
@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements ACRenderStateSourceEntity {

    @Unique
    private Entity alexscaves$sourceEntityRaw;

    @Unique
    private float alexscaves$sourcePartialTickRaw;

    @Override
    public Entity ac_getSourceEntityRaw() {
        return this.alexscaves$sourceEntityRaw;
    }

    @Override
    public void ac_setSourceEntityRaw(Entity entity) {
        this.alexscaves$sourceEntityRaw = entity;
    }

    @Override
    public float ac_getSourcePartialTickRaw() {
        return this.alexscaves$sourcePartialTickRaw;
    }

    @Override
    public void ac_setSourcePartialTickRaw(float partialTick) {
        this.alexscaves$sourcePartialTickRaw = partialTick;
    }
}
