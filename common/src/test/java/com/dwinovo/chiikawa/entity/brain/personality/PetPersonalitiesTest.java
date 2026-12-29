package com.dwinovo.chiikawa.entity.brain.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.data.WorkData;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.entity.brain.errand.view.DayPhase;
import com.dwinovo.chiikawa.pack.KindRead;
import com.dwinovo.chiikawa.pack.KindSet;
import com.dwinovo.chiikawa.testing.TestErrands;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PetPersonalitiesTest {
    private static final ResourceLocation CHIIKAWA = ResourceLocation.fromNamespaceAndPath("chiikawa", "chiikawa");
    private static final ResourceLocation USAGI = ResourceLocation.fromNamespaceAndPath("chiikawa", "usagi");
    private static final ResourceLocation HACHIWARE = ResourceLocation.fromNamespaceAndPath("chiikawa", "hachiware");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void clearLoaded() {
        PetPersonalities.KIND.slot().replace(Map.of());
    }

    @Test
    void unparsableFileFallsBackToTheDefaultPersonality() {
        KindRead<Personality> loaded = read(Map.of(
            CHIIKAWA, JsonParser.parseString("{ \"intent_multipliers\": { \"chiikawa:harvest\": 1.2 } }"),
            USAGI, JsonParser.parseString("{ \"randomness\": \"very\" }")), WorkData.HARVEST);
        PetPersonalities.KIND.slot().replace(loaded.values());

        assertEquals(Set.of(CHIIKAWA), loaded.values().keySet());
        assertEquals(1, loaded.errors().size());
        assertTrue(loaded.errors().get(0).contains(USAGI.toString()), loaded.errors()::toString);
        assertTrue(loaded.warnings().isEmpty(), loaded.warnings()::toString);

        assertEquals(1.2F, PetPersonalities.get(CHIIKAWA).multiplier(WorkData.HARVEST, DayPhase.DAY), 1.0E-6F);
        assertSame(Personality.DEFAULT, PetPersonalities.get(USAGI));
        assertSame(Personality.DEFAULT, PetPersonalities.get(HACHIWARE));
    }

    @Test
    void warnsAboutUnknownIntentIdsButKeepsThePersonality() {
        KindRead<Personality> loaded = read(Map.of(HACHIWARE, JsonParser.parseString("""
            {
              "intent_multipliers": { "chiikawa:play_music": 1.3, "chiikawa:sing": 2.0 },
              "routine": { "EVENING": { "chiikawa:dance": 1.5 } }
            }
            """)), WorkData.PLAY_MUSIC);

        assertEquals(Set.of(HACHIWARE), loaded.values().keySet());
        assertTrue(loaded.errors().isEmpty(), loaded.errors()::toString);
        assertEquals(2, loaded.warnings().size(), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(0).contains("chiikawa:dance"), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(1).contains("chiikawa:sing"), loaded.warnings()::toString);
    }

    @Test
    void anErrandIsKnownByTheFilesThePacksHaveAndNotByWhatTheCodeRegisters() {
        KindRead<Personality> loaded = read(Map.of(HACHIWARE, JsonParser.parseString(
            "{ \"intent_multipliers\": { \"chiikawa:play_music\": 1.3 } }")));

        assertEquals(Set.of(HACHIWARE), loaded.values().keySet());
        assertEquals(1, loaded.warnings().size(), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(0).contains("chiikawa:play_music"), loaded.warnings()::toString);
    }

    /** @return what a reload makes of these personalities beside the shipped files of these errands */
    private static KindRead<Personality> read(Map<ResourceLocation, JsonElement> personalities, ResourceLocation... errands) {
        Map<ResourceLocation, JsonElement> shipped = new HashMap<>(TestErrands.shippedFiles());
        shipped.keySet().retainAll(Set.of(errands));
        return KindSet.of(PackType.SERVER_DATA, List.of(PetPersonalities.KIND, Errands.KIND))
            .read(Map.of(PetPersonalities.KIND, personalities, Errands.KIND, shipped))
            .of(PetPersonalities.KIND);
    }
}
