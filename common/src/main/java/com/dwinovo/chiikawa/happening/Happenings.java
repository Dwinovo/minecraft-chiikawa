package com.dwinovo.chiikawa.happening;

import com.dwinovo.chiikawa.episode.EpisodeHappenings;
import com.dwinovo.chiikawa.fleeting.Feelings;
import com.dwinovo.chiikawa.fleeting.Splitting;
import com.dwinovo.chiikawa.gifting.GiftHappenings;
import java.util.List;

/** The one outlet of what happens in the world, and the one place its listeners are named, for every loader. */
public final class Happenings {
    private static final HappeningOutlet OUTLET = new HappeningOutlet(List.of(
        GiftHappenings::heard,
        EpisodeHappenings::heard,
        Splitting::heard,
        Feelings::heard));

    private Happenings() {
    }

    /** Reports something that happened, once, where it happens. Server-side. */
    public static void report(Happening happening) {
        OUTLET.report(happening);
    }
}
