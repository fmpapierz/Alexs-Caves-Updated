package com.github.alexmodguy.alexscaves.server.entity;
import com.github.alexmodguy.alexscaves.platform.Registration;
import com.github.alexmodguy.alexscaves.platform.services.RegistrationProvider;
import com.github.alexmodguy.alexscaves.platform.services.RegistryObject;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.frog.FrogVariant;
import net.minecraft.world.entity.variant.SpawnPrioritySelectors;

public class ACFrogRegistry {

    public static final RegistrationProvider<FrogVariant> DEF_REG = Registration.create(Registries.FROG_VARIANT, AlexsCaves.MODID);

    public static final RegistryObject<FrogVariant, FrogVariant> PRIMORDIAL = DEF_REG.register("primordial", () -> new FrogVariant(new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "entity/primordial_frog")), SpawnPrioritySelectors.EMPTY));

}
