package com.github.alexmodguy.alexscaves.citadel.server.tick;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.citadel.server.tick.modifier.TickRateModifier;
import com.github.alexmodguy.alexscaves.citadel.server.tick.modifier.TickRateModifierType;
import com.github.alexmodguy.alexscaves.citadel.server.world.CitadelServerData;
import com.github.alexmodguy.alexscaves.server.message.SyncTickRateMessage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ServerTickRateTracker extends TickRateTracker {
    public static final int MS_PER_TICK = 50;
    public static final Logger LOGGER = LogManager.getLogger("citadel-server-tick");

    public MinecraftServer server;

    public ServerTickRateTracker(MinecraftServer server) {
        this.server = server;
    }

    public ServerTickRateTracker(MinecraftServer server, CompoundTag tag) {
        this(server);
        fromTag(tag);
    }

    public void addTickRateModifier(TickRateModifier modifier) {
        tickRateModifierList.add(modifier);
        sync();
    }

    /**
     * Removes a modifier ahead of its natural expiry and tells the clients about it. Removing straight out of
     * {@link #tickRateModifierList} would leave every client running the modifier until their own copy expires,
     * which for a slow-motion modifier is the slowed-down client clock counting out the whole duration again.
     */
    public void removeTickRateModifier(TickRateModifier modifier) {
        if (tickRateModifierList.remove(modifier)) {
            sync();
        }
    }

    @Override
    public void tickEntityAtCustomRate(Entity entity) {
        if(!entity.level().isClientSide() && entity.level() instanceof ServerLevel){
            ((ServerLevel)entity.level()).tickNonPassenger(entity);
        }
    }

    @Override
    protected void sync() {
        AlexsCaves.sendMSGToAll(new SyncTickRateMessage(toTag()));
    }

    public int getServerTickLengthMs() {
        int i = MS_PER_TICK;
        for (TickRateModifier modifier : tickRateModifierList) {
            if (modifier.getType() == TickRateModifierType.GLOBAL) {
                i *= modifier.getTickRateMultiplier();
            }
        }
        if (i <= 0) {
            return 1;
        }
        return i;
    }

    public static ServerTickRateTracker getForServer(MinecraftServer server) {
        return CitadelServerData.get(server).getOrCreateTickRateTracker();
    }

    public static void modifyTickRate(Level level, TickRateModifier modifier) {
        if (level instanceof ServerLevel serverLevel) {
            getForServer(serverLevel.getServer()).addTickRateModifier(modifier);
        }
    }
}
