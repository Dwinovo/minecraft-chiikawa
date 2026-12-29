package com.dwinovo.chiikawa.spawn;

import net.minecraft.world.entity.TamableAnimal;

/**
 * Whether a pet may leave the world now, as a stray cat of the game's does: one nobody has tamed, that has been about
 * for as long as {@link WildSettings} say it lingers.
 *
 * <p>Only a pet that came from the wild is ever asked about: any other is made persistent as it arrives, and the game
 * keeps what is persistent, named pets among them. When and how far from a player one that may leave does so is the
 * game's business too.
 */
public final class WildLeaving {
    private WildLeaving() {
    }

    /** Asks and changes nothing: the game calls this as often as it likes. */
    public static boolean mayLeave(TamableAnimal pet) {
        return !pet.isTame()
            && WildSettings.current().map(settings -> pet.tickCount > settings.lingerTicks()).orElse(false);
    }
}
