package com.dwinovo.chiikawa.entity.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.data.WorkData;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.KindRead;
import com.dwinovo.chiikawa.pack.KindSet;
import com.dwinovo.chiikawa.testing.TestErrands;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a reload does with a job file that is wrong: it costs that job its work and nothing else. */
class JobWorkTest {
    private static final Set<ResourceLocation> JOBS = Set.of(JobIds.FARMER, JobIds.FENCER);
    private static final Set<ResourceLocation> ERRANDS = Set.of(WorkData.HARVEST, WorkData.PLANT, WorkData.MELEE);
    private static final Sight FIELD = new Sight(5, 1, 10.0, 30, 3);
    private static final String SIGHT = "\"sight\": { \"radius\": 5, \"vertical_range\": 1, \"forget_distance\": 10.0,"
        + " \"backoff_step_ticks\": 30, \"empty_streak_limit\": 3 }";

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aFileIsReadAsAnOrderedListOfErrandIds() {
        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FARMER, JsonParser.parseString("{ \"work\": [\"chiikawa:plant\", \"chiikawa:harvest\"], " + SIGHT + " }")));

        assertEquals(Map.of(JobIds.FARMER, new JobWork(List.of(WorkData.PLANT, WorkData.HARVEST), Optional.of(FIELD))),
            loaded.values());
        assertTrue(loaded.errors().isEmpty(), loaded.errors()::toString);
        assertTrue(loaded.warnings().isEmpty(), loaded.warnings()::toString);
    }

    @Test
    void aFileNamedForNoJobIsWarnedAboutAndSkipped() {
        ResourceLocation stranger = new ResourceLocation("chiikawa", "baker");
        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FENCER, JsonParser.parseString("{ \"work\": [\"chiikawa:melee\"] }"),
            stranger, JsonParser.parseString("{ \"work\": [\"chiikawa:harvest\"] }")));

        assertEquals(Set.of(JobIds.FENCER), loaded.values().keySet());
        assertTrue(loaded.errors().isEmpty(), loaded.errors()::toString);
        assertEquals(1, loaded.warnings().size(), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(0).contains("chiikawa:baker"), loaded.warnings()::toString);
    }

    @Test
    void anErrandThatNoPackHasIsWarnedAboutAndTheWorkKept() {
        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FARMER, JsonParser.parseString("{ \"work\": [\"chiikawa:harvest\", \"chiikawa:sulk\"], " + SIGHT + " }")));

        assertEquals(Map.of(JobIds.FARMER, new JobWork(List.of(WorkData.HARVEST,
            new ResourceLocation("chiikawa", "sulk")), Optional.of(FIELD))), loaded.values());
        assertTrue(loaded.errors().isEmpty(), loaded.errors()::toString);
        assertEquals(1, loaded.warnings().size(), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(0).contains("chiikawa:sulk") && loaded.warnings().get(0).contains("chiikawa:farmer"),
            loaded.warnings()::toString);
    }

    @Test
    void aFileThatDoesNotParseCostsOnlyItsOwnJobItsWork() {
        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FARMER, JsonParser.parseString("{ \"work\": \"harvest\" }"),
            JobIds.FENCER, JsonParser.parseString("{ \"work\": [\"chiikawa:melee\"] }")));

        assertEquals(Set.of(JobIds.FENCER), loaded.values().keySet());
        assertEquals(1, loaded.errors().size(), loaded.errors()::toString);
        assertTrue(loaded.errors().get(0).contains("chiikawa:farmer"), loaded.errors()::toString);
    }

    @Test
    void aJobWithWorkDoneToBlocksAndNoSightOffersNoWork() {
        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FARMER, JsonParser.parseString("{ \"work\": [\"chiikawa:harvest\", \"chiikawa:plant\"] }"),
            JobIds.FENCER, JsonParser.parseString("{ \"work\": [\"chiikawa:melee\"] }")));

        assertEquals(Set.of(JobIds.FENCER), loaded.values().keySet());
        assertEquals(1, loaded.errors().size(), loaded.errors()::toString);
        assertTrue(loaded.errors().get(0).contains("chiikawa:farmer") && loaded.errors().get(0).contains("sight"),
            loaded.errors()::toString);
    }

    @Test
    void aJobWithNoWorkDoneToBlocksNeedsNoSightAndMayHaveOne() {
        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FENCER, JsonParser.parseString("{ \"work\": [\"chiikawa:melee\"], " + SIGHT + " }")));

        assertEquals(Map.of(JobIds.FENCER, new JobWork(List.of(WorkData.MELEE), Optional.of(FIELD))), loaded.values());
        assertTrue(loaded.errors().isEmpty(), loaded.errors()::toString);
    }

    @Test
    void aSightWithoutAFieldOrWithANumberOutOfRangeCostsItsJobItsWork() {
        for (String broken : new String[] {
            "\"sight\": { \"radius\": 5, \"vertical_range\": 1, \"forget_distance\": 10.0, \"backoff_step_ticks\": 30 }",
            "\"sight\": { \"radius\": -1, \"vertical_range\": 1, \"forget_distance\": 10.0, \"backoff_step_ticks\": 30,"
                + " \"empty_streak_limit\": 3 }",
            "\"sight\": { \"radius\": 5, \"vertical_range\": 1, \"forget_distance\": 10.0, \"backoff_step_ticks\": 0,"
                + " \"empty_streak_limit\": 3 }"}) {
            KindRead<JobWork> loaded = read(Map.of(
                JobIds.FARMER, JsonParser.parseString("{ \"work\": [\"chiikawa:harvest\"], " + broken + " }")));

            assertTrue(loaded.values().isEmpty(), broken);
            assertEquals(1, loaded.errors().size(), loaded.errors()::toString);
        }
    }

    @Test
    void anErrandWhoseFileIsBrokenIsNoErrandToTheJobThatListsIt() {
        Map<ResourceLocation, JsonElement> errands = errandFiles();
        errands.put(WorkData.HARVEST, JsonParser.parseString("{ \"action\": \"chiikawa:harvest_block\" }"));

        KindRead<JobWork> loaded = read(Map.of(
            JobIds.FARMER, JsonParser.parseString("{ \"work\": [\"chiikawa:harvest\"] }")), errands);

        assertEquals(Set.of(JobIds.FARMER), loaded.values().keySet(), "no work done to blocks is left, so no sight is asked for");
        assertEquals(1, loaded.warnings().size(), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(0).contains("unknown errand chiikawa:harvest"), loaded.warnings()::toString);
    }

    private static Map<ResourceLocation, JsonElement> errandFiles() {
        Map<ResourceLocation, JsonElement> files = new HashMap<>(TestErrands.shippedFiles());
        files.keySet().retainAll(ERRANDS);
        return files;
    }

    private static KindRead<JobWork> read(Map<ResourceLocation, JsonElement> jobs) {
        return read(jobs, errandFiles());
    }

    /** @return what a reload makes of these job files beside these errand files */
    private static KindRead<JobWork> read(Map<ResourceLocation, JsonElement> jobs, Map<ResourceLocation, JsonElement> errands) {
        DataKind<JobWork> kind = JobWork.kind(JOBS::contains);
        return KindSet.of(PackType.SERVER_DATA, List.of(kind, Errands.KIND))
            .read(Map.of(kind, jobs, Errands.KIND, errands))
            .of(kind);
    }
}
