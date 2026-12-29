package com.dwinovo.chiikawa.testing;

import com.dwinovo.chiikawa.entity.brain.errand.view.RoleOffer;
import com.dwinovo.chiikawa.episode.EpisodeDefinition;
import com.dwinovo.chiikawa.episode.EpisodeDefinitions;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

/** An episode for tests that only need there to be one: two pets, and a walk of a block from the lead to the other. */
public final class TestEpisodes {
    /** The pet the episode is played with. */
    public static final UUID PARTNER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    /** The pet the view is of. */
    public static final UUID SELF = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
    /** An episode under way. */
    public static final UUID UNDER_WAY = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    /** The episode's id. */
    public static final ResourceLocation EPISODE = ResourceLocation.fromNamespaceAndPath("chiikawa", "test_episode");

    private static final String JSON = """
        { "trigger": { "type": "encounter", "lead": "lead", "chance": 0.05, "notice_distance": 8 },
          "roles": { "lead": { "cast": [ ["minecraft:fox"] ], "priority": 30 },
                     "partner": { "cast": [ ["minecraft:cow"] ], "priority": 80 } },
          "stages": [
            { "until": { "type": "all_done", "within_ticks": 300 },
              "roles": { "lead": { "approach": { "to": "partner", "distance": 1 } } } },
            { "until": { "type": "time", "ticks": 80 },
              "roles": { "lead": { "acting": [ { "pose": "pose" } ] }, "partner": { "acting": [ { "pose": "pose" } ] } } } ],
          "max_ticks": 1200, "cooldown_ticks": 12000, "retry_ticks": 100 }""";

    private TestEpisodes() {
    }

    /** @return the episode */
    public static EpisodeDefinition episode() {
        return EpisodeDefinitions.KIND.read(Map.of(EPISODE, JsonParser.parseString(JSON))).values().get(EPISODE);
    }

    /** @return the lead role of it, thought of with {@link #PARTNER} */
    public static RoleOffer idea() {
        return new RoleOffer(EPISODE, episode(), "lead", Optional.empty(), Map.of("lead", SELF, "partner", PARTNER));
    }

    /** @return the other role, which {@link #PARTNER} has asked for */
    public static RoleOffer asked() {
        return new RoleOffer(EPISODE, episode(), "partner", Optional.of(UNDER_WAY), Map.of("lead", PARTNER, "partner", SELF));
    }
}
