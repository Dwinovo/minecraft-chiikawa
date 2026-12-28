package com.dwinovo.chiikawa.happening;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Which happenings a filter written in a file lets through. */
class HappeningFilterTest {
    private static final ResourceLocation WEEDING = ResourceLocation.fromNamespaceAndPath("chiikawa", "weeding");
    private static final ResourceLocation HUNTING = ResourceLocation.fromNamespaceAndPath("chiikawa", "hunting");

    @Test
    void passingAnExamCountsOnlyForTheLicenceAndTheGradeNamed() {
        HappeningFilter filter = new HappeningFilter.PassedExam(WEEDING, 5);

        assertTrue(filter.matches(new Happening.PassedExam(null, WEEDING, 5)));
        assertFalse(filter.matches(new Happening.PassedExam(null, WEEDING, 4)), "the next grade up is another story");
        assertFalse(filter.matches(new Happening.PassedExam(null, HUNTING, 5)), "another licence");
        assertFalse(filter.matches(new Happening.Treated(null, Happening.Treat.MEAL)), "nothing to do with exams");
    }
}
