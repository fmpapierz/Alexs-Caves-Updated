package com.github.alexmodguy.alexscaves.mixin;

import com.github.alexmodguy.alexscaves.citadel.server.generation.SurfaceRulesManager;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Feeds the surface rules {@code ACSurfaceRules#setup} accumulates in {@link SurfaceRulesManager} into worldgen.
 *
 * <p>AC used to get this hook from Citadel's own {@code NoiseGeneratorSettingsMixin}; that went away with the Citadel
 * dependency, leaving the rules registered but never consumed, so AC's cave biomes generated as plain vanilla stone.
 *
 * <p>This has to survive real Citadel being on the classpath alongside AC. Citadel's mixin injects at HEAD and
 * unconditionally cancels, which introduces an early {@code ARETURN} that {@code @ModifyReturnValue} cannot see: every
 * injector's target instructions are resolved in the applicator's {@code INJECT_PREPARE} pass, before any injector
 * emits bytecode in {@code INJECT_APPLY}, so a return-value modifier binds only to the accessor's original single
 * return and Citadel's cancellation then skips it entirely. Raising priority does not help - priority orders emission,
 * not resolution.
 *
 * <p>{@code @WrapMethod} is immune to that, because it does not emit anything during injection at all. Its injector
 * only registers the handler ({@code WrapMethodInjector#inject} -> {@code WrapMethodApplicatorExtension.offerWrapper});
 * the actual rewrite happens in {@code IExtension#postApply}, which {@code TargetClassContext#applyMixins} runs only
 * after {@code MixinApplicatorStandard#apply} has finished every mixin for the class. Whatever the target method's body
 * is at that point - vanilla, or vanilla plus Citadel's injected cancellation - is moved wholesale into a synthetic
 * method and becomes {@code original}. Mixin also funnels every config's mixins for one target into a single
 * {@code TargetClassContext}, so this holds regardless of which mixin applied first: mod load order, mixin config order
 * and priority cannot change the outcome, and Citadel's own merged rules are preserved rather than replaced.
 *
 * <p>{@code require = 1} is explicit rather than inherited: the NeoForge config sets {@code defaultRequire = 0}, so
 * without it a future breakage of this injector would silently stop AC's surface rules on NeoForge instead of failing
 * the launch.
 */
@Mixin(value = NoiseGeneratorSettings.class, priority = 1500)
public class NoiseGeneratorSettingsMixin {

    /**
     * Per-settings-instance latch, mirroring Citadel's own {@code citadel$hasMerged}. Safe because
     * {@code ACSurfaceRules#setup} populates {@link SurfaceRulesManager} at mod init, long before the first chunk
     * generates; if rule registration ever moved to a datapack-reload hook this cache would pin a stale merge.
     */
    @Unique
    private SurfaceRules.RuleSource alexscaves$mergedSurfaceRule;

    @WrapMethod(method = "surfaceRule", require = 1)
    private SurfaceRules.RuleSource alexscaves$mergeOverworldRules(Operation<SurfaceRules.RuleSource> original) {
        SurfaceRules.RuleSource merged = this.alexscaves$mergedSurfaceRule;
        if (merged == null) {
            merged = SurfaceRulesManager.mergeOverworldRules(original.call());
            this.alexscaves$mergedSurfaceRule = merged;
        }
        return merged;
    }
}
