package com.github.alexmodguy.alexscaves.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("effectActive")
    boolean isEffectActive();

    // Installing a post chain by id. GameRenderer#setPostEffect(Identifier) is private in vanilla and public
    // in the NeoForge-patched jar, so an @Invoker would resolve against two different access modifiers; the
    // two fields it writes are private in BOTH jars, and its whole body is `postEffectId = id;
    // effectActive = true;`. Writing them directly is therefore byte-for-byte equivalent and identical on
    // both loaders. Clearing goes the other way -- clearPostEffect() is public in both, so it needs no
    // accessor at all.
    //
    // These are @Accessors, not injections, so the repo's `injectors.defaultRequire: 0` cannot silently
    // delete them: Mixin throws InvalidAccessorException at apply time if the field is gone. `require` is
    // not a valid attribute here and is deliberately absent.
    @Accessor("postEffectId")
    void setPostEffectId(Identifier id);

    @Accessor("effectActive")
    void setEffectActive(boolean active);
}
