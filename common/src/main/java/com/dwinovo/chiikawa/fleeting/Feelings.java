package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.happening.Happening;
import net.minecraft.server.level.ServerLevel;

/** A pet that shows a feeling takes back the friends of it that have been out long enough. */
public final class Feelings {
    private Feelings() {
    }

    /** Server-side. */
    public static void heard(Happening happening) {
        if (!(happening instanceof Happening.Showed showed) || !(showed.pet().level() instanceof ServerLevel level)) {
            return;
        }
        FleetingFriend.of(level, showed.pet().getUUID()).stream()
            .filter(FleetingFriend::settled)
            .filter(friend -> friend.friend().filter(found -> found.mood() == showed.reaction()).isPresent())
            .forEach(FleetingFriend::dissolve);
    }
}
