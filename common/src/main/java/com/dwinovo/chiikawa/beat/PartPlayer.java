package com.dwinovo.chiikawa.beat;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.voice.PetSpeech;
import java.util.Optional;

/**
 * One pet playing a part for as long as it lasts, in a role of an episode or at a pastime of its own: it plays the opening
 * beat, the recurring beat each time it comes round, and the closing beat as it lets go. Held by the step the pet plays
 * its part in. The part's pose is not its to hold: the step claims it, and the executor shows it.
 */
public final class PartPlayer {
    /** What a part is made of: the beats it plays. */
    public interface Script {
        /** @return what it does as it begins */
        Optional<Beat> begin();

        /** @return what it does over and over while it lasts */
        Optional<Beat.Recurring> nowAndThen();

        /** @return what it does as it is over */
        Optional<Beat> end();
    }

    private final Script side;
    private final PetSpeech.Delivery delivery;
    /** When the recurring beat comes round next, in game time. */
    private long nextBeat;

    private PartPlayer(Script side, PetSpeech.Delivery delivery, long nextBeat) {
        this.side = side;
        this.delivery = delivery;
        this.nextBeat = nextBeat;
    }

    /**
     * The part begins: the pet plays the opening beat.
     *
     * @param gameTime the current game time
     * @param delivery how the lines of the opening and closing beats come to be said: cued by a scene, or the pet's own
     *        chatter. What the recurring beat says is a flourish that comes round again, and is always chatter.
     * @return the part under way, to be ticked while it lasts and ended when it is over
     */
    public static PartPlayer begin(AbstractPet pet, Script side, long gameTime, PetSpeech.Delivery delivery) {
        side.begin().ifPresent(beat -> beat.play(pet, delivery));
        return new PartPlayer(side, delivery, side.nowAndThen()
            .map(recurring -> gameTime + recurring.nextWait(pet.getRandom()))
            .orElse(Long.MAX_VALUE));
    }

    /** Plays the recurring beat when it is due. */
    public void tick(AbstractPet pet, long gameTime) {
        side.nowAndThen().filter(recurring -> gameTime >= nextBeat).ifPresent(recurring -> {
            recurring.beat().play(pet, PetSpeech.Delivery.CHATTER);
            nextBeat = gameTime + recurring.nextWait(pet.getRandom());
        });
    }

    /** The part is over, however it ended: the closing beat. */
    public void end(AbstractPet pet) {
        side.end().ifPresent(beat -> beat.play(pet, delivery));
    }
}
