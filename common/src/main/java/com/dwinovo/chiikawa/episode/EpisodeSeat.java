package com.dwinovo.chiikawa.episode;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/**
 * A pet's place in an episode under way: which one, and which role. Held by the pet's mind and saved with the pet, so
 * that a loaded pet takes its place again.
 *
 * @param episode the episode under way
 * @param role the role the pet plays in it
 */
public record EpisodeSeat(UUID episode, String role) {
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", episode);
        tag.putString("Role", role);
        return tag;
    }

    public static EpisodeSeat load(CompoundTag tag) {
        return new EpisodeSeat(tag.getUUID("Id"), tag.getString("Role"));
    }
}
