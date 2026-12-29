package com.dwinovo.chiikawa.gifting;

import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.happening.Happening;
import java.util.Optional;

/**
 * What of the things that happen can put a present in a pet's mind: each happening is one of the
 * {@link GiftOccasion occasions}, which the pet it happened to is told of.
 */
public final class GiftHappenings {
    private GiftHappenings() {
    }

    /** Tells the pet of the occasion, with what it may set aside for its owner because of it. Server-side. */
    public static void heard(Happening happening) {
        PetMind.post(happening.pet(), occasion(happening));
    }

    private static Message.Occasion occasion(Happening happening) {
        if (happening instanceof Happening.FoundSomething found) {
            return new Message.Occasion(GiftOccasion.FOUND_SOMETHING, Optional.of(found.item()));
        }
        if (happening instanceof Happening.GotPaid) {
            return new Message.Occasion(GiftOccasion.GOT_PAID, Optional.empty());
        }
        if (happening instanceof Happening.PassedExam) {
            return new Message.Occasion(GiftOccasion.PASSED_EXAM, Optional.empty());
        }
        if (happening instanceof Happening.Treated) {
            return new Message.Occasion(GiftOccasion.WAS_TREATED, Optional.empty());
        }
        if (happening instanceof Happening.FilmFull film) {
            return new Message.Occasion(GiftOccasion.FILM_FULL, Optional.of(film.roll()));
        }
        throw new IllegalArgumentException("something happened that nobody knows: " + happening);
    }
}
