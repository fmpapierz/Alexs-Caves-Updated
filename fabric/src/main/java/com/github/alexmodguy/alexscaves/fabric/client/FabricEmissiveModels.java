package com.github.alexmodguy.alexscaves.fabric.client;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.baked.ACFullbrightBlockModels;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;

/**
 * Fabric wiring for AC's emissive block models. NeoForge wraps the finished bake result in
 * {@code ModelEvent.ModifyBakingResult}; the Fabric equivalent is model-loading-api's per-state
 * {@code AfterBakeBlock} modifier, registered in the WRAP phase since this wraps rather than replaces.
 * The {@code emissive_block_models} config is checked inside the callback rather than at registration time,
 * mirroring NeoForge's per-bake-event check.
 */
public final class FabricEmissiveModels {

    private FabricEmissiveModels() {
    }

    public static void register() {
        ModelLoadingPlugin.register(pluginContext ->
                pluginContext.modifyBlockModelAfterBake().register(ModelModifier.WRAP_PHASE, (model, context) -> {
                    if (!AlexsCaves.CLIENT_CONFIG.emissiveBlockModels.get()
                            || !ACFullbrightBlockModels.isFullbright(context.state())) {
                        return model;
                    }
                    return new FabricFullbrightBlockModel(model);
                }));
    }
}
