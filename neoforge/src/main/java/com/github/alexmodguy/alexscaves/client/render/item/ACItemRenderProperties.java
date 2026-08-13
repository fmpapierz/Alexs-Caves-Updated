package com.github.alexmodguy.alexscaves.client.render.item;

import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Empty by design. In 1.21.1 this supplied AC's {@code BlockEntityWithoutLevelRenderer} (the ISTER) through
 * {@code IClientItemExtensions#getCustomRenderer}; 26.2 removed both, and custom in-hand/GUI item geometry now
 * goes through the vanilla special-model pipeline instead — see
 * {@link com.github.alexmodguy.alexscaves.client.render.item.ACSpecialItemRenderer} in {@code :common},
 * registered on {@code RegisterSpecialModelRendererEvent} as {@code alexscaves:istack} by
 * {@code NeoForgeClientProxy}, and selected per item by {@code "model": "minecraft:special"} in the item JSON.
 * The per-item draw logic that used to live behind the ISTER is in {@code ACItemstackRenderer}.
 *
 * <p>The class only survives because {@code ClientProxy#getISTERProperties()} still returns an object; nothing
 * reads it. It can be deleted together with that hook.</p>
 */
public class ACItemRenderProperties implements IClientItemExtensions {
}
