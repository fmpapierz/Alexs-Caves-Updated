package com.github.alexmodguy.alexscaves.client.event;

import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.SubmarineEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.PossessesCamera;
import com.github.alexmodguy.alexscaves.server.item.RaygunItem;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/**
 * Loader-agnostic client hooks that each loader invokes from a vanilla site it reaches its own way:
 * NeoForge from its event bus, Fabric from a mixin. (Contrast {@link ACClientEventHandlers}, whose
 * methods Citadel dispatches to on both loaders.)
 */
public final class ACClientEventHooks {

    private ACClientEventHooks() {
    }

    /**
     * Mirrors NeoForge's {@code EntityTickEvent.Post}, which on the client fires from exactly two sites:
     * after {@code entity.tick()} in {@code ClientLevel#tickNonPassenger}, and after {@code this.tick()}
     * but before {@code positionRider} in {@code Entity#rideTick}.
     */
    public static void onEntityTickPost(Entity tickedEntity) {
        if (!(tickedEntity instanceof LivingEntity entity)) {
            return;
        }
        if (!entity.level().isClientSide()) {
            return;
        }
        // 26.2: Item#inventoryTick is ServerLevel-only, so the raygun's client-side UseTime ramp -- what the
        // beam, the gun model's charge-up and the firing sound all read -- lost its only caller. Restore it
        // here, on the client tick of every living entity, which is the set Inventory#tick used to reach.
        RaygunItem.clientTickUseTime(entity);
        if (entity.hasEffect(ACEffectRegistry.STUNNED)) {
            // 26.2: StunnedEffect.applyEffectTick is now ServerLevel-only (Level.addParticle is a no-op on the
            // server), so the original client-side stun-star spawn was silently dropped. Restore it on the
            // client entity tick — the star orbits the entity by id, offset by a random angle.
            if (entity.level().getRandom().nextFloat() < entity.getBbWidth() * 0.12F) {
                entity.level().addParticle(ACParticleRegistry.STUN_STAR.get(),
                        entity.getX(), entity.getEyeY(), entity.getZ(),
                        entity.getId(), entity.level().getRandom().nextFloat() * 360, 0);
            }
        }
        if (entity.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE) && entity.isAlive()) {
            int trailPointer = ClientProxy.darknessTrailPointerMap.getOrDefault(entity, -1);
            Vec3 latest = entity.position();
            if (ClientProxy.darknessTrailPosMap.get(entity) == null) {
                Vec3[] trailPositions = new Vec3[64];
                if (trailPointer == -1) {
                    Arrays.fill(trailPositions, latest);
                }
                ClientProxy.darknessTrailPosMap.put(entity, trailPositions);
            }
            if (++trailPointer == ClientProxy.darknessTrailPosMap.get(entity).length) {
                trailPointer = 0;
            }
            ClientProxy.darknessTrailPointerMap.put(entity, trailPointer);
            Vec3[] vector3ds = ClientProxy.darknessTrailPosMap.get(entity);
            vector3ds[trailPointer] = latest;
            ClientProxy.darknessTrailPosMap.put(entity, vector3ds);
        } else if (ClientProxy.darknessTrailPosMap.containsKey(entity)) {
            ClientProxy.darknessTrailPosMap.remove(entity);
            ClientProxy.darknessTrailPointerMap.remove(entity);
        }
    }

    /** Mirrors NeoForge's {@code RenderHandEvent} handler. Hand-agnostic, as on NeoForge. */
    public static boolean shouldCancelHandRender() {
        return Minecraft.getInstance().getCameraEntity() instanceof PossessesCamera;
    }

    /**
     * Mirrors NeoForge's {@code RenderBlockScreenEffectEvent} handler for the WATER overlay only; the
     * overlay-type discrimination stays at each loader's call site.
     */
    public static boolean shouldCancelWaterScreenEffect(Player player) {
        return player != null && player.isPassenger() && player.getVehicle() instanceof SubmarineEntity;
    }
}
