package com.dwinovo.chiikawa.gifting;

import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.happening.Happening;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

/**
 * What of the things that happen can put a present in a pet's mind: each happening is one of the
 * {@link GiftOccasion occasions}, which the pet it happened to is told of.
 */
public final class GiftHappenings {
    private GiftHappenings() {
    }

    /** Tells the pet of the occasion, with what it may set aside for its owner because of it. Server-side. */
    public static void heard(ServerLevel level, Happening happening) {
        Message.Occasion occasion = switch (happening) {
            case Happening.FoundSomething found ->
                new Message.Occasion(GiftOccasion.FOUND_SOMETHING, Optional.of(found.item()));
            case Happening.GotPaid paid -> new Message.Occasion(GiftOccasion.GOT_PAID, Optional.empty());
            case Happening.PassedExam passed -> new Message.Occasion(GiftOccasion.PASSED_EXAM, Optional.empty());
            case Happening.Treated treated -> new Message.Occasion(GiftOccasion.WAS_TREATED, Optional.empty());
            case Happening.FilmFull film -> new Message.Occasion(GiftOccasion.FILM_FULL, Optional.of(film.roll()));
        };
        PetMind.post(happening.pet(), occasion);
    }
}
