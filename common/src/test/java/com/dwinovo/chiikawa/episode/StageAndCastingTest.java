package com.dwinovo.chiikawa.episode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** When a stage is over, and who a pet says yes to when it is asked to take a role. */
class StageAndCastingTest {
    private static final int ASK_PRIORITY = 30;

    @Test
    void aStageOfSoLongIsOverAfterThatLong() {
        StageEnd time = new StageEnd.Time(80);

        assertEquals(StageEnd.Progress.GOING_ON, time.check(79, Set.of("a"), Set.of("a")));
        assertEquals(StageEnd.Progress.OVER, time.check(80, Set.of(), Set.of("a")));
    }

    @Test
    void aStageWaitingForEveryoneIsCalledOffIfTheyAreNotAllDoneInTime() {
        StageEnd allDone = new StageEnd.AllDone(300);

        assertEquals(StageEnd.Progress.GOING_ON, allDone.check(299, Set.of("a"), Set.of("a", "b")));
        assertEquals(StageEnd.Progress.OVER, allDone.check(1, Set.of("a", "b"), Set.of("a", "b")));
        assertEquals(StageEnd.Progress.FAILED, allDone.check(300, Set.of("a"), Set.of("a", "b")));
    }

    @Test
    void aPetThatIsDoingNothingOrOnlyPotteringAboutSaysYes() {
        assertTrue(Casting.saysYes(true, false, false, ASK_PRIORITY, OptionalInt.empty()));
        assertTrue(Casting.saysYes(true, false, false, ASK_PRIORITY, OptionalInt.of(10)));
    }

    @Test
    void aPetOnAnErrandOfTheSamePriorityOrMoreSaysNo() {
        assertFalse(Casting.saysYes(true, false, false, ASK_PRIORITY, OptionalInt.of(30)), "picking up is as important");
        assertFalse(Casting.saysYes(true, false, false, ASK_PRIORITY, OptionalInt.of(50)), "work is more");
    }

    @Test
    void aPetThatMayNotOrHasLatelyOrIsTakenSaysNo() {
        assertFalse(Casting.saysYes(false, false, false, ASK_PRIORITY, OptionalInt.empty()), "its owner will not let it");
        assertFalse(Casting.saysYes(true, true, false, ASK_PRIORITY, OptionalInt.empty()), "played it lately");
        assertFalse(Casting.saysYes(true, false, true, ASK_PRIORITY, OptionalInt.empty()), "in another episode");
    }
}
