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
        return switch (happening) {
            case Happening.FoundSomething found ->
                Optional.of(new Message.Occasion(GiftOccasion.FOUND_SOMETHING, Optional.of(found.item())));
            case Happening.GotPaid paid -> Optional.of(new Message.Occasion(GiftOccasion.GOT_PAID, Optional.empty()));
            case Happening.PassedExam passed ->
                Optional.of(new Message.Occasion(GiftOccasion.PASSED_EXAM, Optional.empty()));
            case Happening.Treated treated ->
                Optional.of(new Message.Occasion(GiftOccasion.WAS_TREATED, Optional.empty()));
            case Happening.FilmFull film ->
                Optional.of(new Message.Occasion(GiftOccasion.FILM_FULL, Optional.of(film.roll())));
            // Neither is an occasion of its own: what one was shown or fed for already is.
            case Happening.Showed showed -> Optional.empty();
            case Happening.Ate ate -> Optional.empty();
        };
    }
}
