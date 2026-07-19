package com.github.alexmodguy.alexscaves.server.block.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.UUID;
import java.util.function.Function;

public class HologramProjectorBlockEntity extends BlockEntity {

    public int tickCount;
    private EntityType entityType;
    private CompoundTag entityTag;
    private Entity displayEntity;
    private Entity prevDisplayEntity;
    private UUID displayUUID;
    private UUID prevDisplayUUID;
    private float prevSwitchProgress;
    private float switchProgress;
    private float previousRotation;
    private float rotation;

    private UUID lastPlayerUUID;

    public HologramProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ACBlockEntityRegistry.HOLOGRAM_PROJECTOR.get(), pos, state);
    }

    public static void tick(Level level, BlockPos blockPos, BlockState state, HologramProjectorBlockEntity entity) {
        entity.tickCount++;
        entity.prevSwitchProgress = entity.switchProgress;
        entity.previousRotation = entity.rotation;
        if (entity.prevDisplayUUID != entity.displayUUID) {
            if (entity.switchProgress < 10.0F) {
                if (entity.switchProgress == 0) {
                    level.playSound((Player) null, blockPos, ACSoundRegistry.HOLOGRAM_STOP.get(), SoundSource.BLOCKS);
                }
                entity.switchProgress++;
            } else {
                entity.prevDisplayEntity = entity.displayEntity;
                entity.prevDisplayUUID = entity.displayUUID;
                entity.markUpdated();
            }
            if (!entity.isRemoved() && level.isClientSide()) {
                AlexsCaves.PROXY.playWorldSound(entity, (byte) 3);
            }
        }
        if (entity.isPlayerRender() && entity.lastPlayerUUID == null) {
            entity.lastPlayerUUID = entity.entityTag.read("UUID", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            entity.markUpdated();
        }
        if (entity.isPlayerRender()) {
            if(entity.lastPlayerUUID == null || entity.displayUUID == null || !entity.lastPlayerUUID.equals(entity.displayUUID)){
                entity.displayUUID = entity.lastPlayerUUID;
                entity.switchProgress = 0.0F;
            }
        } else if (entity.displayEntity != null) {
            if(entity.displayUUID != entity.displayEntity.getUUID()){
                entity.displayUUID = entity.displayEntity.getUUID();
                entity.switchProgress = 0.0F;
            }
        }
        float redstoneSignal = level.getBestNeighborSignal(blockPos) * 1F;
        if (redstoneSignal > 0.0F) {
            entity.rotation = entity.rotation + redstoneSignal;
        }
    }

    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.getString("EntityType").ifPresent(str -> this.entityType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(str)));
        this.entityTag = input.read("EntityTag", CompoundTag.CODEC).orElse(null);
        this.rotation = input.getFloatOr("Rotation", 0.0F);
        this.lastPlayerUUID = input.read("LastPlayerUUID", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }

    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.entityType != null) {
            output.putString("EntityType", BuiltInRegistries.ENTITY_TYPE.getKey(this.entityType).toString());
        }
        if (this.entityTag != null) {
            output.store("EntityTag", CompoundTag.CODEC, this.entityTag);
        }
        output.putFloat("Rotation", this.rotation);
        if (lastPlayerUUID != null) {
            output.store("LastPlayerUUID", net.minecraft.core.UUIDUtil.CODEC, lastPlayerUUID);
        }
    }

    // DEAD in 26.2: the render bounding box moved off BlockEntity (NeoForge's IBlockEntityExtension no longer
    // declares it) onto the renderer, as IBlockEntityRendererExtension#getRenderBoundingBox(T). Nothing calls
    // this. The live version is HologramProjectorBlockRenderer#getRenderBoundingBox; without it NeoForge
    // frustum-tests the projector against its unit cube and the hologram vanishes when the block leaves view.
    // The other AC block entities that still declare this method (AbyssalAltar, Ambersol, ConversionCrucible,
    // Magnet, NuclearFurnace, SirenLight, TeslaBulb) are dead the same way and need the same move.
    @Deprecated
    public AABB getRenderBoundingBox() {
        BlockPos pos = this.getBlockPos();
        float f = displayEntity == null ? 1.0F : Math.max(displayEntity.getBbWidth(), displayEntity.getBbHeight());
        return new AABB(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2).inflate(Math.max(f - 0.5F, 1F));
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    public void setEntity(EntityType entityType, CompoundTag entityTag, float playerRot) {
        this.entityType = entityType;
        this.entityTag = entityTag;
        this.rotation = playerRot;
        displayEntity = null;
        lastPlayerUUID = null;
    }

    public boolean isPlayerRender() {
        return entityType == net.minecraft.world.entity.EntityTypes.PLAYER;
    }

    public UUID getLastPlayerUUID() {
        return isPlayerRender() ? lastPlayerUUID : null;
    }

    public Entity getDisplayEntity(Level level) {
        if (isPlayerRender()) {
            return null;
        }
        if (displayEntity == null && entityType != null) {
            displayEntity = EntityType.loadEntityRecursive(entityTag, level, new net.minecraft.world.entity.EntitySpawnRequest(net.minecraft.world.entity.EntitySpawnReason.LOAD, false), net.minecraft.world.entity.EntityProcessor.NOP);
        }
        if (displayEntity == null && prevDisplayEntity != null) {
            return prevDisplayEntity;
        }
        return displayEntity;
    }

    public float getSwitchAmount(float partialTicks) {
        return (prevSwitchProgress + (switchProgress - prevSwitchProgress) * partialTicks) * 0.1F;
    }

    public float getRotation(float partialTicks) {
        return previousRotation + (rotation - previousRotation) * partialTicks;
    }

    private void markUpdated() {
        this.setChanged();
        this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
    }

    public void setRemoved() {
        AlexsCaves.PROXY.clearSoundCacheFor(this);
        level.playSound((Player) null, this.getBlockPos(), ACSoundRegistry.HOLOGRAM_STOP.get(), SoundSource.BLOCKS);
        super.setRemoved();
    }
}
