package com.github.alexmodguy.alexscaves.server.block.blockentity;

import com.github.alexmodguy.alexscaves.server.block.SirenLightBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class SirenLightBlockEntity extends BlockEntity {
    private float onProgress;
    private float prevOnProgress;

    private float sirenRotation;
    private float prevSirenRotation;

    private int color = -1;

    public SirenLightBlockEntity(BlockPos pos, BlockState state) {
        super(ACBlockEntityRegistry.SIREN_LIGHT.get(), pos, state);
        if (state.getValue(SirenLightBlock.POWERED)) {
            prevOnProgress = onProgress = 10.0F;
        }
    }

    public static void tick(Level level, BlockPos blockPos, BlockState state, SirenLightBlockEntity entity) {
        entity.prevOnProgress = entity.onProgress;
        entity.prevSirenRotation = entity.sirenRotation;
        boolean powered = state.getValue(SirenLightBlock.POWERED);

        if (powered && entity.onProgress < 10.0F) {
            entity.onProgress += 1F;
        } else if (!powered && entity.onProgress > 0.0F) {
            entity.onProgress -= 1F;
        }
        if (powered) {
            entity.sirenRotation += entity.onProgress * 2F + 0.25F;
        }
    }

    public float getOnProgress(float partialTicks) {
        return (prevOnProgress + (onProgress - prevOnProgress) * partialTicks) * 0.1F;
    }

    public float getSirenRotation(float partialTicks) {
        return (prevSirenRotation + (sirenRotation - prevSirenRotation) * partialTicks);
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.color = input.getIntOr("Color", -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Color", this.color);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }


    /**
     * Stores an RGB colour; a negative value is the "never dyed" sentinel that {@link #getColor} turns into the
     * default green.
     *
     * <p>The alpha mask is load-bearing. 26.2's {@code DyeColor} constructor runs its text colour through
     * {@code ARGB.opaque}, so {@code DyeColor#getTextColor} now returns {@code 0xFF______} where pre-26.2 it
     * returned bare RGB - every dye colour arrives with the sign bit set and would read straight back out as
     * undyed. White is worse than the rest: {@code 0xFFFFFFFF} IS -1, so it also equals the initial value and
     * this method would return false, refusing the interaction outright.
     */
    public boolean setColor(int setTo) {
        int rgb = setTo & 0xFFFFFF;
        if (this.color == rgb) return false;
        this.color = rgb;
        this.setChanged();
        level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 2);
        return true;
    }

    /** RGB, no alpha - callers that need to tint with it supply their own (see SirenLightBlockRenderer). */
    public int getColor() {
        return color < 0 ? 0X00FF00 : color;
    }

    public AABB getRenderBoundingBox() {
        BlockPos pos = this.getBlockPos();
        BlockPos min = pos.offset(-3, -3, -3);
        BlockPos max = pos.offset(4, 4, 4);
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

}
