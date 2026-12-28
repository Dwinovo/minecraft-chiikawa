package com.dwinovo.chiikawa.entity.brain.errand.impl;

import com.dwinovo.chiikawa.entity.brain.errand.Check;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandCategory;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandSettings;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandTunings;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandType;
import com.dwinovo.chiikawa.entity.brain.errand.Offer;
import com.dwinovo.chiikawa.entity.brain.errand.Offers;
import com.dwinovo.chiikawa.entity.brain.errand.Plan;
import com.dwinovo.chiikawa.entity.brain.errand.rest.RestStore;
import com.dwinovo.chiikawa.entity.brain.errand.run.Routine;
import com.dwinovo.chiikawa.entity.brain.errand.step.Amble;
import com.dwinovo.chiikawa.entity.brain.errand.step.Goal;
import com.dwinovo.chiikawa.entity.brain.errand.step.PickUp;
import com.dwinovo.chiikawa.entity.brain.errand.step.ScratchHead;
import com.dwinovo.chiikawa.entity.brain.errand.step.WalkTo;
import com.dwinovo.chiikawa.entity.brain.errand.view.PetView;
import com.dwinovo.chiikawa.entity.brain.errand.view.PickableItem;
import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

/**
 * Misses a keepsake that is gone from the pet's bag, see {@code PetKeepsakes}. The pet does not know where it went: it
 * wanders about and scratches its head over it, for as long as it has it on its mind; and when it sees it lying, it goes
 * and takes it, whatever the owner has said about picking things up, since it is the pet's own. It ranks above pottering
 * about and the pastimes, so a pet looking for something has no time for them, and below everything a pet is wanted
 * for. A pet that would be in bed looks for nothing until it is up.
 */
public final class LookForKeepsakeErrand implements ErrandType<LookForKeepsakeErrand.Looking, ErrandTunings.LookFor> {
    /** The brain's own mover takes the pet right up to the thing; the walk is done when the pet is near enough to take it. */
    private static final int RIGHT_UP_TO_IT = 0;

    /** What the pet is doing about it. */
    public sealed interface Looking extends Plan {
    }

    /**
     * It has seen it lying, and goes for it.
     *
     * @param item the item entity's id
     */
    public record Fetch(UUID item) implements Looking {
        @Override
        public Optional<GlobalPos> destination(PetView view) {
            return view.keepsakeLying().map(PickableItem::where);
        }

        @Override
        public Optional<String> subject() {
            return Optional.of(item.toString());
        }
    }

    /** It has no idea where it is, and looks about. */
    public record Search() implements Looking {
    }

    @Override
    public ResourceLocation id() {
        return ErrandIds.LOOK_FOR_KEEPSAKE;
    }

    @Override
    public ErrandCategory category() {
        return ErrandCategory.KEEPSAKE;
    }

    @Override
    public Codec<ErrandTunings.LookFor> tuningCodec() {
        return ErrandTunings.LookFor.CODEC;
    }

    @Override
    public Offers<Looking> offers(PetView view, ErrandTunings.LookFor tuning) {
        Optional<PickableItem> lying = view.keepsakeLying();
        if (lying.isPresent()) {
            return Offers.of(Offer.of(new Fetch(lying.get().id())));
        }
        return view.keepsakeOnMind() && SleepErrand.timeToSleep(view).isEmpty()
            ? Offers.of(Offer.of(new Search()))
            : Offers.none(Check.fail("nothing_lost"));
    }

    @Override
    public Check stillWanted(Looking plan, PetView view, ErrandTunings.LookFor tuning) {
        boolean wanted = switch (plan) {
            case Fetch fetch -> view.keepsakeLying().filter(lying -> lying.id().equals(fetch.item())).isPresent();
            // Once it sees it, it stops looking about and goes for it.
            case Search search -> view.keepsakeLying().isEmpty() && view.keepsakeOnMind()
                && SleepErrand.timeToSleep(view).isEmpty();
        };
        return wanted ? Check.OK : Check.fail("nothing_lost");
    }

    @Override
    public Routine routine(Looking plan, ErrandSettings<ErrandTunings.LookFor> settings) {
        ErrandTunings.LookFor tuning = settings.tuning();
        return switch (plan) {
            case Fetch fetch -> Routine.of(
                Routine.step(() -> new WalkTo(new Goal.Creature(fetch.item()), tuning.fetch().speed(), RIGHT_UP_TO_IT,
                    tuning.fetch().pickupDistance(), tuning.fetch().maxWalkTicks(), tuning.fetch().noWayTicks())),
                Routine.step(() -> new PickUp(fetch.item(), PickableItem::isOwnKeepsake)));
            case Search search -> Routine.of(
                Routine.step(() -> Amble.stroll(tuning.strollSpeed(), tuning.strollRadius(), tuning.strollAttempts(),
                    tuning.strollTicks())),
                Routine.step(() -> new ScratchHead(tuning.scratchChance(), tuning.scratchTicks())));
        };
    }

    @Override
    public RestStore.Kind restStore() {
        return RestStore.subjects();
    }
}
