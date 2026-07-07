package com.github.alexmodguy.alexscaves.server.entity;

import com.github.alexmodguy.alexscaves.server.entity.util.GummyColors;
import com.github.alexmodguy.alexscaves.server.misc.ACMath;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Custom {@link EntityDataSerializer}s. Loader-agnostic: instead of NeoForge's ENTITY_DATA_SERIALIZERS registry,
 * each serializer registers into vanilla's static {@link EntityDataSerializers} table (the canonical map used for
 * network sync) at class-load. Fields are exposed as {@link Supplier}s so read sites ({@code X.get()}) are
 * unchanged from the old {@code DeferredHolder} form.
 */
public class ACEntityDataRegistry {

    private static <T> Supplier<EntityDataSerializer<T>> register(EntityDataSerializer<T> serializer) {
        EntityDataSerializers.registerSerializer(serializer);
        return () -> serializer;
    }

    public static final Supplier<EntityDataSerializer<Optional<Vec3>>> OPTIONAL_VEC_3 =
            register(EntityDataSerializer.forValueType(ACMath.OPTIONAL_VEC3_STREAM_CODEC));
    public static final Supplier<EntityDataSerializer<GummyColors>> GUMMY_COLOR =
            register(EntityDataSerializer.forValueType(GummyColors.STREAM_CODEC));
    // Vanilla EntityDataSerializers.OPTIONAL_UUID and COMPOUND_TAG were removed in 26.2; re-provide them here.
    public static final Supplier<EntityDataSerializer<Optional<UUID>>> OPTIONAL_UUID =
            register(EntityDataSerializer.forValueType(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC)));
    public static final Supplier<EntityDataSerializer<CompoundTag>> COMPOUND_TAG =
            register(EntityDataSerializer.forValueType(ByteBufCodecs.COMPOUND_TAG));
    public static final Supplier<EntityDataSerializer<CompoundTag>> TRUSTED_COMPOUND_TAG =
            register(EntityDataSerializer.forValueType(ByteBufCodecs.TRUSTED_COMPOUND_TAG));

    /** Forces class-init (and thus registration of the serializers above). Called from each loader's bootstrap. */
    public static void init() {
    }
}
