package com.dwinovo.chiikawa.happening;

import com.dwinovo.chiikawa.gifting.GiftHappenings;
import java.util.List;
import net.minecraft.server.level.ServerLevel;

/** The one outlet of what happens in the world, and the one place its listeners are named, for every loader. */
public final class Happenings {
    private static final HappeningOutlet OUTLET = new HappeningOutlet(List.of(
        GiftHappenings::heard));

    private Happenings() {
    }

    /** Reports something that happened, once, where it happens. Server-side. */
    public static void report(ServerLevel level, Happening happening) {
        OUTLET.report(level, happening);
    }
}
