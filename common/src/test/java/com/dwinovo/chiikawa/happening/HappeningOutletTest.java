package com.dwinovo.chiikawa.happening;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class HappeningOutletTest {
    @Test
    void aFailingListenerDoesNotKeepTheOthersFromHearing() {
        List<String> heard = new ArrayList<>();
        HappeningOutlet outlet = new HappeningOutlet(List.of(
            (level, happening) -> heard.add("first"),
            (level, happening) -> {
                throw new IllegalStateException("broken on purpose");
            },
            (level, happening) -> heard.add("last")));

        // The outlet hands both on without looking at them, so no world is needed.
        outlet.report(null, new Happening.Treated(null, Happening.Treat.SNACK));

        assertEquals(List.of("first", "last"), heard);
    }
}
