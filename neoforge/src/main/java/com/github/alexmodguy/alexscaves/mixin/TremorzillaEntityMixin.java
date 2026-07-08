package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.entity.living.TremorzillaEntity;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Re-adds the NeoForge-only {@code IEntityExtension#canBeRiddenUnderFluidType} override that was removed from the
 * common {@link TremorzillaEntity} (FluidType has no vanilla/Fabric analogue). Tremorzilla always keeps its rider
 * while submerged.
 */
@Mixin(TremorzillaEntity.class)
public class TremorzillaEntityMixin {

    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        return true;
    }
}
