package com.dwinovo.chiikawa.gifting;

import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.happening.Happening;
import java.util.Optional;

/**
 * What of the things that happen can put a present in a pet's mind: a happening that is one of the
 * {@link GiftOccasion occasions} is told to the pet it happened to.
 */
public final class GiftHappenings {
    private GiftHappenings() {
    }

    /** Tells the pet of the occasion, with what it may set aside for its owner because of it. Server-side. */
    public static void heard(Happening happening) {
        occasionOf(happening).ifPresent(occasion -> PetMind.post(happening.pet(), occasion));
    }

    private static Optional<Message.Occasion> occasionOf(Happening happening) {
        if (happening instanceof Happening.FoundSomething found) {
            return Optional.of(new Message.Occasion(GiftOccasion.FOUND_SOMETHING, Optional.of(found.item())));
        }
        if (happening instanceof Happening.GotPaid) {
            return Optional.of(new Message.Occasion(GiftOccasion.GOT_PAID, Optional.empty()));
        }
        if (happening instanceof Happening.PassedExam) {
            return Optional.of(new Message.Occasion(GiftOccasion.PASSED_EXAM, Optional.empty()));
        }
        if (happening instanceof Happening.Treated) {
            return Optional.of(new Message.Occasion(GiftOccasion.WAS_TREATED, Optional.empty()));
        }
        if (happening instanceof Happening.FilmFull film) {
            return Optional.of(new Message.Occasion(GiftOccasion.FILM_FULL, Optional.of(film.roll())));
        }
        // Neither is an occasion of its own: what one was shown or fed for already is.
        if (happening instanceof Happening.Showed || happening instanceof Happening.Ate) {
            return Optional.empty();
        }
        throw new IllegalArgumentException("something happened that nobody knows: " + happening);
    }
}
