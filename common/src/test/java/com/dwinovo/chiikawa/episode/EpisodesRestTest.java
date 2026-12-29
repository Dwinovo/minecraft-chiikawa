package com.dwinovo.chiikawa.episode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** How long pets leave an episode alone with each other. */
class EpisodesRestTest {
    private static final ResourceLocation CLING = ResourceLocation.fromNamespaceAndPath("chiikawa", "cling");
    private static final ResourceLocation GREETING = ResourceLocation.fromNamespaceAndPath("chiikawa", "crab_greeting");

    private final Episodes episodes = new Episodes();
    private final UUID pet = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void aPetLeavesThatEpisodeWithThatPetAloneUntilTheRestIsOver() {
        episodes.rest(CLING, pet, other, 1200, 0);

        assertTrue(episodes.cooling(CLING, pet, other, 1199));
        assertFalse(episodes.cooling(CLING, pet, other, 1200), "over");
        assertFalse(episodes.cooling(GREETING, pet, other, 600), "another episode with the same pet");
        assertFalse(episodes.cooling(CLING, pet, UUID.randomUUID(), 600), "the same episode with another pet");
        assertFalse(episodes.cooling(CLING, other, pet, 600), "the other pet rests of its own");
    }

    @Test
    void aRestThatIsLetGoOfIsForgotten() {
        episodes.rest(CLING, pet, other, 1300, 100);
        assertEquals(1100, episodes.restLeft(CLING, pet, other, 200));

        episodes.rest(CLING, pet, other, 200, 200);

        assertEquals(0, episodes.restLeft(CLING, pet, other, 200));
    }

    @Test
    void restsAreSavedWithTheWorld() {
        episodes.rest(CLING, pet, other, 1200, 0);

        Tag saved = Episodes.CODEC.encodeStart(NbtOps.INSTANCE, episodes).getOrThrow();
        Episodes loaded = Episodes.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();

        assertEquals(1000, loaded.restLeft(CLING, pet, other, 200));
    }
}
