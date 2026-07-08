package com.github.alexmodguy.alexscaves.citadel.server.world;

import com.github.alexmodguy.alexscaves.citadel.server.tick.ServerTickRateTracker;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;

import javax.annotation.Nonnull;

public class CitadelServerData extends SavedData {

    private static final String IDENTIFIER = "citadel_world_data";

    private MinecraftServer server;

    private ServerTickRateTracker tickRateTracker = null;

    public CitadelServerData(MinecraftServer server) {
        super();
        this.server = server;
    }

    public static SavedDataType<CitadelServerData> type(MinecraftServer server) {
        return new SavedDataType<CitadelServerData>(Identifier.fromNamespaceAndPath("alexscaves", "vendored_" + IDENTIFIER), () -> new CitadelServerData(server), codec(server), null);
    }

    // The save data is just an opaque CompoundTag of the tick-rate tracker; wrap CompoundTag.CODEC so we keep the old NBT layout.
    private static Codec<CitadelServerData> codec(MinecraftServer server) {
        return CompoundTag.CODEC.xmap(tag -> load(server, tag), CitadelServerData::save);
    }

    @Nonnull
    public static CitadelServerData get(MinecraftServer server) {
        SavedDataStorage storage = server.overworld().getDataStorage();
        CitadelServerData data = storage.computeIfAbsent(type(server));
        data.setDirty();
        return data;
    }

    public static CitadelServerData load(MinecraftServer server, CompoundTag tag) {
        CitadelServerData data = new CitadelServerData(server);
        if(tag.contains("TickRateTracker")){
            data.tickRateTracker = new ServerTickRateTracker(server, tag.getCompoundOrEmpty("TickRateTracker"));
        }else{
            data.tickRateTracker = new ServerTickRateTracker(server);
        }
        return data;
    }

    public ServerTickRateTracker getOrCreateTickRateTracker(){
        if(tickRateTracker == null){
            tickRateTracker = new ServerTickRateTracker(server);
        }
        return tickRateTracker;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if(tickRateTracker != null){
            tag.put("TickRateTracker", tickRateTracker.toTag());
        }
        return tag;
    }
}
