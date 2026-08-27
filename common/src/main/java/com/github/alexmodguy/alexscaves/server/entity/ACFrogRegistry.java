package com.github.alexmodguy.alexscaves.server.entity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.animal.frog.FrogVariant;

public class ACFrogRegistry {

    // FrogVariant is a datapack (dynamic) registry in 26.2 - the entry itself lives at
    // data/alexscaves/frog_variant/primordial.json and cannot be code-registered on either loader.
    public static final ResourceKey<FrogVariant> PRIMORDIAL = ResourceKey.create(Registries.FROG_VARIANT, Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "primordial"));

}
