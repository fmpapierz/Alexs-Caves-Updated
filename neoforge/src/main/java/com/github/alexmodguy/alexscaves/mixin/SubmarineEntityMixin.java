package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Re-adds the NeoForge-only {@code IEntityExtension#canBeRiddenUnderFluidType} override that was removed from the
 * common {@link SubmarineEntity} (FluidType has no vanilla/Fabric analogue). Lets the submarine keep its rider while
 * submerged in any fluid that supports boating.
 */
@Mixin(SubmarineEntity.class)
public class SubmarineEntityMixin {

    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        return type.supportsBoating(null);
    }
}
