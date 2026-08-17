package com.github.alexmodguy.alexscaves.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.illager.Evoker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// In 26.2, Entity.isAlliedTo(Entity) is declared `final` on Entity and no illager subclass overrides it,
// so this @Inject can no longer resolve against Evoker.class (the method is not in Evoker's bytecode).
// Kept optional (require = 0) so the dedicated server boots; possessed-allegiance is recovered via the
// LivingEntityMixin.setLastHurtByMob retarget logic until a correct Entity-level re-anchor is wired.
@Mixin(Evoker.class)
public abstract class IllagerMixin {

    // TODO(26.2-runtime): re-anchor isAlliedTo override — Entity.isAlliedTo(Entity) is now final in 26.2
    // and Evoker no longer overrides it; possessed illagers can't be excluded from team-allegiance here.
    @Inject(
            method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(value = "HEAD"),
            cancellable = true,
            remap = true,
            require = 0
    )
    private void ac_isAlliedTo(Entity other, CallbackInfoReturnable<Boolean> cir) {
        if (isPossessed((Entity) (Object) this) || (other != null && isPossessed(other))) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private static boolean isPossessed(Entity e) {
        // Services.ENTITY_DATA, not Entity#getPersistentData(): the latter is a NeoForge EXTENSION method with no
        // import line, so it compiles fine in :neoforge and vanishes in :common. This is the same abstraction
        // TotemOfPossessionItem#setPossessed writes through, so the two stay in step.
        return com.github.alexmodguy.alexscaves.platform.Services.ENTITY_DATA.getPersistentData(e)
                .getBooleanOr("TotemPossessed", false);
    }
}
