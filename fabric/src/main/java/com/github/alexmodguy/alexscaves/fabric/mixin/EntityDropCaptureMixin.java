package com.github.alexmodguy.alexscaves.fabric.mixin;

import com.github.alexmodguy.alexscaves.fabric.event.FabricDropCapture;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * The interception half of {@link FabricDropCapture} (NeoForge's {@code Entity#captureDrops} patch): while a
 * capture is active for this entity, the {@link ItemEntity} built inside {@code spawnAtLocation} goes into the
 * capture list instead of the level. All {@code spawnAtLocation} overloads — and with them the vanilla death
 * drops: {@code dropFromLootTable}, {@code dropCustomDeathLoot}, {@code dropEquipment} — funnel through the
 * wrapped {@code Vec3} overload's single {@code addFreshEntity} call.
 */
@Mixin(Entity.class)
public abstract class EntityDropCaptureMixin {

    @WrapOperation(
            method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
            require = 1)
    private boolean alexscaves$captureDrop(ServerLevel level, Entity spawned, Operation<Boolean> original) {
        List<ItemEntity> capture = FabricDropCapture.getActiveCapture((Entity) (Object) this);
        if (capture != null && spawned instanceof ItemEntity item) {
            capture.add(item);
            return true;
        }
        return original.call(level, spawned);
    }
}
