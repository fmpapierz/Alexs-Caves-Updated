package com.github.alexmodguy.alexscaves.citadel.client.rewards;

import com.github.alexmodguy.alexscaves.citadel.server.entity.CitadelEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Vendored Citadel cape rewards: a small list of (uuid set, id, texture) entries that
 * {@code AbstractClientPlayerCapeMixin} swaps into the player's skin.
 *
 * <p>Citadel gated these behind a cape-picker screen and only showed one once the player had opted in through it.
 * Alex's Caves ships no such screen, so the first cape a player qualifies for is worn by default; the
 * {@code CitadelCapeType} / {@code CitadelCapeDisabled} tags are still honoured, so a mod that does offer the
 * picker keeps working and a player who turned capes off stays without one.
 */
public class CitadelCapes {

    private static final List<Cape> CAPES = new ArrayList<>();

    public static void addCapeFor(List<UUID> uuids, String identifier, Identifier texture) {
        CAPES.add(new Cape(List.copyOf(uuids), identifier, texture));
    }

    public static List<Cape> getCapesFor(UUID uuid) {
        return CAPES.stream().filter(cape -> cape.isFor(uuid)).toList();
    }

    @Nullable
    public static Cape getById(String identifier) {
        for (Cape cape : CAPES) {
            if (cape.getIdentifier().equals(identifier)) {
                return cape;
            }
        }
        return null;
    }

    @Nullable
    private static Cape getFirstApplicable(UUID uuid) {
        for (Cape cape : CAPES) {
            if (cape.isFor(uuid)) {
                return cape;
            }
        }
        return null;
    }

    @Nullable
    public static Cape getCurrentCape(Player player) {
        if (CAPES.isEmpty()) {
            return null;
        }
        CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(player);
        if (tag.getBooleanOr("CitadelCapeDisabled", false)) {
            return null;
        }
        String chosen = tag.getStringOr("CitadelCapeType", "");
        return chosen.isEmpty() ? getFirstApplicable(player.getUUID()) : getById(chosen);
    }

    public static class Cape {
        private final List<UUID> isFor;
        private final String identifier;
        private final Identifier texture;

        public Cape(List<UUID> isFor, String identifier, Identifier texture) {
            this.isFor = isFor;
            this.identifier = identifier;
            this.texture = texture;
        }

        public List<UUID> getIsFor() {
            return isFor;
        }

        public String getIdentifier() {
            return identifier;
        }

        public Identifier getTexture() {
            return texture;
        }

        public boolean isFor(UUID uuid) {
            return isFor.contains(uuid);
        }
    }
}
