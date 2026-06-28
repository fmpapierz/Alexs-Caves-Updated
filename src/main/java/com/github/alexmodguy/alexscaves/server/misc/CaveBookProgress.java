package com.github.alexmodguy.alexscaves.server.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.server.entity.CitadelEntityData;
import com.github.alexthe666.citadel.server.message.PropertiesMessage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CaveBookProgress {

    public static final String PLAYER_CAVE_BOOK_PROGRESS_TAG = "AlexsCavesBookProgress";

    private Map<String, Subcategory> unlockedPages = new HashMap<>();

    private CaveBookProgress(CompoundTag tag) {
        ListTag listTag = tag.getListOrEmpty("Pages");
        for (int i = 0; i < listTag.size(); ++i) {
            CompoundTag compoundtag = listTag.getCompoundOrEmpty(i);
            unlockedPages.put(compoundtag.getStringOr("Category", ""), Subcategory.getByOrdinal(compoundtag.getIntOr("SubCategory", 0)));
        }
    }

    public static CaveBookProgress getCaveBookProgress(Player player) {
        CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(player);
        CompoundTag tag1 = tag.getCompoundOrEmpty(PLAYER_CAVE_BOOK_PROGRESS_TAG);
        return new CaveBookProgress(tag1);
    }

    public static void saveCaveBookProgress(CaveBookProgress caveBookProgress, Player player) {
        CompoundTag savedTag = caveBookProgress.save();
        CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(player);
        tag.put(PLAYER_CAVE_BOOK_PROGRESS_TAG, savedTag);
        CitadelEntityData.setCitadelTag(player, tag);
        if (!player.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PropertiesMessage("CitadelTagUpdate", tag, player.getId()));
        } else {
            // 26.2: PacketDistributor.sendToServer was removed; serverbound payloads use ClientPacketDistributor.
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PropertiesMessage("CitadelTagUpdate", tag, player.getId()));
        }
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag listTag = new ListTag();
        for (Map.Entry<String, Subcategory> entry : unlockedPages.entrySet()) {
            CompoundTag innerTag = new CompoundTag();
            innerTag.putString("Category", entry.getKey());
            innerTag.putInt("SubCategory", entry.getValue().ordinal());
            listTag.add(innerTag);
        }
        tag.put("Pages", listTag);
        return tag;
    }


    public boolean unlockNextFor(String biomeCategory) {
        int prev = unlockedPages.getOrDefault(biomeCategory, Subcategory.EMPTY).ordinal();
        if (prev >= Subcategory.values().length - 1) {
            return false;
        } else {
            if(Subcategory.canUnlockNext(biomeCategory, prev)){
                Subcategory unlocked = AlexsCaves.COMMON_CONFIG.onlyOneResearchNeeded.get() ? Subcategory.getLastUnlockableFor(biomeCategory) : Subcategory.getByOrdinal(prev + 1);
                unlockedPages.put(biomeCategory, unlocked);
                return true;
            }
            return false;
        }
    }

    public boolean isUnlockedFor(String biomeCategory, Subcategory subcategory) {
        int prev = unlockedPages.getOrDefault(biomeCategory, Subcategory.EMPTY).ordinal();
        return subcategory.ordinal() <= prev;
    }


    public Subcategory getLastUnlockedCategory(String biomeCategory) {
        return unlockedPages.getOrDefault(biomeCategory, Subcategory.EMPTY);
    }


    public boolean isUnlockedFor(String key) {
        Subcategory subcategory = getSubcategoryFromPage(key);
        String biomeCategory = getBiomeFromPage(key);
        return isUnlockedFor(biomeCategory, subcategory);
    }

    public String getBiomeFromPage(String key) {
        int lastIndexOfUnderscore = key.lastIndexOf("_");
        if (lastIndexOfUnderscore >= 0 && lastIndexOfUnderscore + 1 < key.length()) {
            return key.substring(0, lastIndexOfUnderscore);
        }
        return "";
    }

    public Subcategory getSubcategoryFromPage(String key) {
        int lastIndexOfUnderscore = key.lastIndexOf("_");
        if (lastIndexOfUnderscore >= 0 && lastIndexOfUnderscore + 1 < key.length()) {
            String subCatStr = key.substring(lastIndexOfUnderscore + 1);
            return Subcategory.valueOf(subCatStr.toUpperCase(Locale.ROOT));
        }
        return Subcategory.EMPTY;
    }

    public enum Subcategory {
        EMPTY,
        GENERAL,
        RESOURCES,
        MOBS,
        UTILITIES,
        SECRETS(ACBiomeRegistry.PRIMORDIAL_CAVES, ACBiomeRegistry.TOXIC_CAVES);

        private final ResourceKey<Biome>[] limitedTo;

        Subcategory(ResourceKey<Biome>... limitedTo) {
            this.limitedTo = limitedTo;
        }

        public static Subcategory getByOrdinal(int subCategory) {
            return Subcategory.values()[Mth.clamp(subCategory, 0, Subcategory.values().length - 1)];
        }

        public static boolean canUnlockNext(String category, int currentLevel){
            Subcategory next = getByOrdinal(currentLevel + 1);
            return next.limitedTo.length == 0 || Arrays.stream(next.limitedTo).anyMatch(biomeResourceKey -> biomeResourceKey.identifier().toString().equals(category));
        }

        public static Subcategory getLastUnlockableFor(String category){
            Subcategory subcategory = SECRETS;
            if(subcategory.limitedTo.length > 0 && Arrays.stream(subcategory.limitedTo).anyMatch(biomeResourceKey -> biomeResourceKey.identifier().toString().equals(category))){
                return subcategory;
            }else{
                return getByOrdinal(subcategory.ordinal() - 1);
            }
        }
    }
}
