package com.dwinovo.chiikawa.happening;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.task.PetTask;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Something that happened to a pet in the world, as a record of what did. The place it happens reports it once, to
 * {@link Happenings}, and whatever follows from it, such as a present in the pet's mind, hears it there. It is told
 * at once, on the server thread, and is not saved or kept waiting.
 */
public sealed interface Happening {
    /** @return the pet it happened to */
    AbstractPet pet();

    /**
     * The pet picked up a little thing lying about, a flower.
     *
     * @param item one of what it picked up, a copy
     */
    record FoundSomething(AbstractPet pet, ItemStack item) implements Happening {
    }

    /**
     * The pet was paid for a slip it finished.
     *
     * @param slip the slip, as it was when it was finished
     */
    record GotPaid(AbstractPet pet, PetTask slip) implements Happening {
    }

    /**
     * The pet heard that it passed an exam.
     *
     * @param licence the qualification
     * @param rank the grade it passed, as the licence calls it
     */
    record PassedExam(AbstractPet pet, ResourceLocation licence, int rank) implements Happening {
    }

    /**
     * Somebody was good to the pet.
     *
     * @param how with what
     */
    record Treated(AbstractPet pet, Treat how) implements Happening {
    }

    /**
     * The last shot of a roll of film the pet carries was taken.
     *
     * @param roll the finished roll, a copy
     */
    record FilmFull(AbstractPet pet, ItemStack roll) implements Happening {
    }

    /**
     * The pet showed how it feels, see {@link AbstractPet#triggerReaction}: whether or not it has a face for it.
     *
     * @param reaction what it showed
     */
    record Showed(AbstractPet pet, PetReaction reaction) implements Happening {
    }

    /**
     * The pet ate something, see {@link com.dwinovo.chiikawa.entity.PetMeals#eat}.
     *
     * @param food one of what it ate, a copy
     */
    record Ate(AbstractPet pet, ItemStack food) implements Happening {
    }

    /** What a pet is treated with. */
    enum Treat {
        /** A snack it likes. */
        SNACK,
        /** A proper meal. */
        MEAL,
        /** Money to spend. */
        MONEY
    }
}
