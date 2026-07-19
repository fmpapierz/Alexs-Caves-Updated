package com.github.alexmodguy.alexscaves.server.entity;

import com.github.alexmodguy.alexscaves.platform.Services;
import com.github.alexmodguy.alexscaves.server.entity.util.GummyColors;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Custom {@link EntityDataSerializer}s, defined loader-agnostically here and registered through the
 * {@link com.github.alexmodguy.alexscaves.platform.services.IEntityDataSerializerService} platform service —
 * NeoForge routes them into {@code NeoForgeRegistries.ENTITY_DATA_SERIALIZERS} and Fabric into
 * {@code FabricEntityDataRegistry}. Writing modded serializers into vanilla's static {@code EntityDataSerializers}
 * table instead throws on NeoForge 26.2 (client/server id desync guard). Fields are exposed as {@link Supplier}s so
 * read sites ({@code X.get()} passed to {@code SynchedEntityData.defineId}) are unchanged.
 */
public class ACEntityDataRegistry {

    private static <T> Supplier<EntityDataSerializer<T>> register(String name, EntityDataSerializer<T> serializer) {
        return Services.ENTITY_DATA_SERIALIZERS.register(name, serializer);
    }

    public static final Supplier<EntityDataSerializer<Optional<Vec3>>> OPTIONAL_VEC_3 =
            register("optional_vec3", EntityDataSerializer.forValueType(ACMath.OPTIONAL_VEC3_STREAM_CODEC));
    public static final Supplier<EntityDataSerializer<GummyColors>> GUMMY_COLOR =
            register("gummy_color", EntityDataSerializer.forValueType(GummyColors.STREAM_CODEC));
    // Vanilla EntityDataSerializers.OPTIONAL_UUID and COMPOUND_TAG were removed in 26.2; re-provide them here.
    public static final Supplier<EntityDataSerializer<Optional<UUID>>> OPTIONAL_UUID =
            register("optional_uuid", EntityDataSerializer.forValueType(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC)));
    public static final Supplier<EntityDataSerializer<CompoundTag>> COMPOUND_TAG =
            register("compound_tag", EntityDataSerializer.forValueType(ByteBufCodecs.COMPOUND_TAG));
    public static final Supplier<EntityDataSerializer<CompoundTag>> TRUSTED_COMPOUND_TAG =
            register("trusted_compound_tag", EntityDataSerializer.forValueType(ByteBufCodecs.TRUSTED_COMPOUND_TAG));

    /** Forces class-init (and thus registration of the serializers above). Called from each loader's bootstrap. */
    public static void init() {
    }
}
