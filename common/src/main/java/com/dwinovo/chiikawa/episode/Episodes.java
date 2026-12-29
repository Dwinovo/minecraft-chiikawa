package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The episodes under way in one dimension, and how long its pets leave each alone with each other, saved with the world
 * as the game's own raids are and ticked with the level.
 */
public class Episodes extends SavedData {
    /** The file this lives in, beside the dimension's other saved data. */
    private static final String FILE = "chiikawa_episodes";

    /** One pet resting from one episode with one other. */
    private record Rest(ResourceLocation episode, UUID pet, UUID other) {
    }

    /** One rest, the way the file lists it. */
    private record SavedRest(ResourceLocation episode, UUID pet, UUID other, long until) {
        private static final Codec<SavedRest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("Episode").forGetter(SavedRest::episode),
            UUIDUtil.CODEC.fieldOf("Pet").forGetter(SavedRest::pet),
            UUIDUtil.CODEC.fieldOf("Other").forGetter(SavedRest::other),
            Codec.LONG.fieldOf("Until").forGetter(SavedRest::until)
        ).apply(instance, SavedRest::new));
    }

    /** The episodes as they are saved. */
    public static final Codec<Episodes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Episode.Saved.CODEC.listOf().optionalFieldOf("Episodes", List.of()).forGetter(Episodes::savedEpisodes),
        SavedRest.CODEC.listOf().optionalFieldOf("Rests", List.of()).forGetter(Episodes::savedRests)
    ).apply(instance, Episodes::load));
    public static final SavedDataType<Episodes> TYPE = new SavedDataType<>(FILE, Episodes::new, CODEC, null);

    private final Map<UUID, Episode> episodes = new LinkedHashMap<>();
    private final Map<Rest, Long> rests = new HashMap<>();

    public static Episodes of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** One tick of every dimension's episodes. */
    public static void tickServer(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            of(level).tick(level);
        }
    }

    /** One tick: each episode under way goes on, and one that is over puts back what it still can. */
    public void tick(ServerLevel level) {
        if (episodes.isEmpty()) {
            return;
        }
        for (Episode episode : List.copyOf(episodes.values())) {
            if (episode.running()) {
                episode.tick(level);
            } else {
                episode.putBack(level);
            }
            if (episode.finished()) {
                episodes.remove(episode.id());
            }
        }
        setDirty();
    }

    /**
     * An episode begins. The pet that took its role up of itself is in it; those in the other bound roles are asked
     * through their inboxes, and it waits for all of them before its first stage.
     *
     * @param cast the pets, by role
     * @param takenUp the role of the pet that took it up itself, which is not asked
     * @return the episode under way
     */
    public Episode begin(ResourceLocation definitionId, EpisodeDefinition definition, Map<String, AbstractPet> cast,
            String takenUp) {
        Map<String, UUID> members = new LinkedHashMap<>();
        cast.forEach((role, pet) -> members.put(role, pet.getUUID()));
        java.util.Set<String> asked = definition.boundRoles();
        asked.remove(takenUp);
        Episode episode = new Episode(this, UUID.randomUUID(), definitionId, definition, members, asked);
        episodes.put(episode.id(), episode);
        episode.start();
        UUID lead = members.get(definition.trigger().lead());
        int askPriority = definition.role(definition.trigger().lead()).priority();
        asked.forEach(role -> PetMind.post(cast.get(role),
            new Message.RoleCall(episode.id(), role, lead, askPriority)));
        setDirty();
        return episode;
    }

    /** @return the episode of this id, while it is under way */
    public Optional<Episode> running(UUID id) {
        return Optional.ofNullable(episodes.get(id)).filter(Episode::running);
    }

    /**
     * A pet is about to be gone from this dimension: whatever it is in is called off, and what it is owed is put back now,
     * while it is still here to take it.
     *
     * @param drop whether it is gone for good, so that things are left where it is rather than in its pockets
     */
    public void departed(AbstractPet pet, ServerLevel level, boolean drop) {
        for (Episode episode : List.copyOf(episodes.values())) {
            if (episode.involves(pet.getUUID())) {
                episode.takeOwed(pet.getUUID()).forEach(entry -> PetMind.post(pet, new Message.Undo(entry, drop)));
                episode.leave(level, pet.getUUID());
                if (episode.finished()) {
                    episodes.remove(episode.id());
                }
                setDirty();
            }
        }
    }

    /** @return whether the pet is resting from this episode with that other pet */
    public boolean cooling(ResourceLocation episode, UUID pet, UUID other, long gameTime) {
        return restLeft(episode, pet, other, gameTime) > 0;
    }

    /** @return how many ticks the pet has left of resting from this episode with that other pet, 0 for none */
    public long restLeft(ResourceLocation episode, UUID pet, UUID other, long gameTime) {
        return Math.max(0L, rests.getOrDefault(new Rest(episode, pet, other), 0L) - gameTime);
    }

    /** Has the pet rest from the episode with the other until then, forgetting the rests that are over. */
    public void rest(ResourceLocation episode, UUID pet, UUID other, long until, long now) {
        rests.values().removeIf(end -> end <= now);
        if (until > now) {
            rests.put(new Rest(episode, pet, other), until);
        } else {
            rests.remove(new Rest(episode, pet, other));
        }
        setDirty();
    }

    private static Episodes load(List<Episode.Saved> running, List<SavedRest> resting) {
        Episodes data = new Episodes();
        for (Episode.Saved saved : running) {
            Episode episode = Episode.load(data, saved);
            data.episodes.put(episode.id(), episode);
        }
        for (SavedRest rest : resting) {
            data.rests.put(new Rest(rest.episode(), rest.pet(), rest.other()), rest.until());
        }
        return data;
    }

    private List<Episode.Saved> savedEpisodes() {
        return episodes.values().stream().map(Episode::save).toList();
    }

    private List<SavedRest> savedRests() {
        return rests.entrySet().stream()
            .map(entry -> new SavedRest(entry.getKey().episode(), entry.getKey().pet(), entry.getKey().other(),
                entry.getValue()))
            .toList();
    }
}
