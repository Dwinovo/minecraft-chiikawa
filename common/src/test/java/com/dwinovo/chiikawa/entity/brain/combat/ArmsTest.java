package com.dwinovo.chiikawa.entity.brain.combat;

import static com.dwinovo.chiikawa.entity.brain.combat.Arms.Kind.BOW;
import static com.dwinovo.chiikawa.entity.brain.combat.Arms.Kind.OTHER;
import static com.dwinovo.chiikawa.entity.brain.combat.Arms.Kind.SWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.entity.brain.combat.Arms.Kind;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** What a pet has to fight with, from what each pocket of its backpack holds. */
class ArmsTest {
    @Test
    void aSwordInHandIsAWeaponAndABowInHandIsOneOnlyWithAnArrowToLoose() {
        assertTrue(Arms.choose(SWORD, List.of(), false).wielding());
        assertTrue(Arms.choose(BOW, List.of(), true).wielding());
        assertFalse(Arms.choose(BOW, List.of(), false).wielding());
        assertFalse(Arms.choose(OTHER, List.of(), true).wielding());
    }

    @Test
    void aWeaponInTheBagIsOneToTakeUpAndTheFirstPocketOfThemIsTheOne() {
        Arms arms = Arms.choose(OTHER, List.of(OTHER, BOW, SWORD), true);

        assertFalse(arms.wielding());
        assertEquals(Optional.of(new Arms.Weapon(1, true)), arms.swap());
        assertEquals(Optional.of(new Arms.Weapon(2, false)), Arms.choose(OTHER, List.of(OTHER, OTHER, SWORD), true).swap());
    }

    @Test
    void aBowInTheBagWithNothingToLooseIsNoWeapon() {
        assertEquals(Optional.empty(), Arms.choose(OTHER, List.of(BOW), false).swap());
        assertEquals(Optional.of(new Arms.Weapon(1, false)), Arms.choose(OTHER, List.of(BOW, SWORD), false).swap());
    }

    @Test
    void theFirstStoragePocketCanHoldAWeapon() {
        assertEquals(Optional.of(new Arms.Weapon(0, false)), Arms.choose(OTHER, List.of(SWORD), true).swap());
    }

    @Test
    void theHandIsNotAPocketToSwapFrom() {
        assertEquals(Optional.empty(), Arms.choose(SWORD, List.of(), true).swap());
    }
}
