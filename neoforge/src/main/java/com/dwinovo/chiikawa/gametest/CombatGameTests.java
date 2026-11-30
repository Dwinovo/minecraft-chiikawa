package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.MIDNIGHT;
import static com.dwinovo.chiikawa.gametest.GameTestKit.count;
import static com.dwinovo.chiikawa.gametest.GameTestKit.holding;
import static com.dwinovo.chiikawa.gametest.GameTestKit.ownedPet;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.WorkData;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.anim.PetAction;
import com.dwinovo.chiikawa.entity.brain.errand.Outcome;
import com.dwinovo.chiikawa.entity.brain.errand.decide.DecisionLog;
import com.dwinovo.chiikawa.entity.brain.errand.step.LiveHandle;
import com.dwinovo.chiikawa.entity.brain.errand.step.Release;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Fighting: a pet with a weapon defends its patch, and one without the means to use it
 * does not pretend to.
 *
 * <p>Damage rather than death is what these watch for. A pet that has landed a hit is a
 * pet that found its target, walked to it and swung; waiting for the zombie to fall only
 * makes the case longer and flakier.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombatGameTests {
    private static final String BATCH = "chiikawa_combat";
    /**
     * Long enough for a pet to notice, close the distance and land one. An archer picks its
     * moment, so a tight clock here measures patience rather than aim.
     */
    private static final int FIGHT_TICKS = 2400;
    private static final int ARROWS = 16;
    /** Longer than a draw and a shot, so that an arrow still to be loosed would have been. */
    private static final int DRAW_WATCH_TICKS = 40;
    /** How long an archer with an empty quiver is watched before we believe it. */
    private static final int LEAVE_IT_TICKS = 400;

    private static final int STAND = 2;
    /** Any cooldown: the cases that loose an arrow by hand look at the shot, not at what comes after it. */
    private static final int COOLDOWN_TICKS = 20;

    /**
     * Night, and not for atmosphere: a zombie stood in the noon sun catches fire and loses
     * health on its own, which would have these cases passing whether or not a pet ever
     * swung at anything. Difficulty has to be real too — peaceful takes the zombie away
     * mid-case and leaves the pet swinging at nothing.
     */
    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, MIDNIGHT);
    }

    /** A sword in hand, a zombie in the yard: the pet goes and deals with it. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = FIGHT_TICKS)
    public static void a_fencer_strikes_what_comes_at_it(GameTestHelper helper) {
        holding(ownedPet(helper, new BlockPos(4, STAND, 4)), Items.IRON_SWORD);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(8, STAND, 4));

        helper.succeedWhen(() -> helper.assertTrue(zombie.isDeadOrDying() || zombie.getHealth() < zombie.getMaxHealth(),
            Component.literal("the fencer never landed a hit")));
    }

    /**
     * A fight is about the foe the pet set off for, and over when that one is down: the pet is done with it, rests from
     * nothing, and sets off for the next the moment it is named, so a field of zombies is cleared one after another.
     *
     * <p>A pet let loose clears what comes by as a hunt, not as a guard, so the fights it is seen to end are those of
     * {@code hunt_melee}: before the foes had grounds they were {@code melee}, which is what a pet at its owner's side
     * fights for with the same foes.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = FIGHT_TICKS)
    public static void a_fencer_goes_on_to_the_next_foe_when_one_falls(GameTestHelper helper) {
        AbstractPet pet = holding(ownedPet(helper, new BlockPos(4, STAND, 4)), Items.IRON_SWORD);
        Zombie first = helper.spawn(EntityType.ZOMBIE, new BlockPos(8, STAND, 4));
        Zombie second = helper.spawn(EntityType.ZOMBIE, new BlockPos(8, STAND, 8));
        for (Zombie zombie : new Zombie[] {first, second}) {
            zombie.setNoAi(true);
            zombie.setHealth(1.0F);
        }

        helper.succeedWhen(() -> {
            helper.assertTrue(!first.isAlive() && !second.isAlive(), Component.literal("the fencer left a zombie standing"));
            helper.assertTrue(pet.getMind().log().entries().stream().anyMatch(entry -> entry instanceof DecisionLog.Ended ended
                && ended.errand().equals(WorkData.HUNT_MELEE) && ended.outcome() instanceof Outcome.Done),
                Component.literal("the fight with the first zombie did not end done"));
            helper.assertFalse(pet.getMind().log().entries().stream().anyMatch(entry -> entry instanceof DecisionLog.Ended ended
                && ended.errand().equals(WorkData.HUNT_MELEE) && ended.outcome() instanceof Outcome.GaveUp),
                Component.literal("the fencer gave up a fight on the way"));
        });
    }

    /**
     * A cow in the same field is a cow, not a target. A fencer that went for whatever moved
     * would clear out a farm it was meant to be guarding.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = LEAVE_IT_TICKS + 100)
    public static void a_fencer_leaves_the_livestock_alone(GameTestHelper helper) {
        holding(ownedPet(helper, new BlockPos(4, STAND, 4)), Items.IRON_SWORD);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(7, STAND, 4));
        float health = cow.getHealth();

        helper.runAtTickTime(LEAVE_IT_TICKS, () -> {
            helper.assertTrue(cow.isAlive() && cow.getHealth() >= health, Component.literal("the fencer went for the cow"));
            helper.succeed();
        });
    }

    /** A bow and a quiver with something in it. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = FIGHT_TICKS)
    public static void an_archer_with_arrows_shoots(GameTestHelper helper) {
        AbstractPet pet = holding(ownedPet(helper, new BlockPos(3, STAND, 4)), Items.BOW);
        pet.pockets().stow(new ItemStack(Items.ARROW, 16));
        // Well inside what a pet can see, and still far enough that this is a bow shot.
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(10, STAND, 4));
        // Standing still. A zombie left to close the distance turns this into a scuffle,
        // and whether the archer got a shot off first comes down to the day it is having.
        zombie.setNoAi(true);

        helper.succeedWhen(() -> helper.assertTrue(zombie.isDeadOrDying() || zombie.getHealth() < zombie.getMaxHealth(),
            Component.literal("the archer never hit anything")));
    }

    /**
     * Told to sit with the bow half drawn, an archer lowers it and does not shoot. The arrow that would have flown is
     * still in the quiver and the zombie is untouched, however long it is watched.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = FIGHT_TICKS)
    public static void an_archer_told_to_sit_mid_draw_does_not_shoot(GameTestHelper helper) {
        AbstractPet pet = holding(ownedPet(helper, new BlockPos(3, STAND, 4)), Items.BOW);
        pet.pockets().stow(new ItemStack(Items.ARROW, ARROWS));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(10, STAND, 4));
        zombie.setNoAi(true);

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(pet.isUsingItem(), Component.literal("the archer never drew its bow")))
            .thenExecute(() -> pet.setPetDirective(PetDirective.STAY))
            .thenWaitUntil(() -> helper.assertFalse(pet.isUsingItem(), Component.literal("the archer told to sit kept its bow raised")))
            .thenExecuteFor(DRAW_WATCH_TICKS, () -> {
                helper.assertFalse(pet.isUsingItem(), Component.literal("the archer told to sit raised its bow again"));
                helper.assertTrue(count(pet, Items.ARROW) == ARROWS, Component.literal("the archer told to sit loosed an arrow"));
                helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), Component.literal("the archer told to sit hit the zombie"));
            })
            .thenSucceed();
    }

    /**
     * A bow and nothing to put in it. The zombie is left alone — an archer out of arrows
     * gives up rather than walking into reach and hitting it with the bow.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = LEAVE_IT_TICKS + 100)
    public static void an_archer_without_arrows_holds_its_fire(GameTestHelper helper) {
        holding(ownedPet(helper, new BlockPos(3, STAND, 4)), Items.BOW);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(12, STAND, 4));
        float health = zombie.getHealth();

        helper.runAtTickTime(LEAVE_IT_TICKS, () -> {
            helper.assertTrue(zombie.isAlive() && zombie.getHealth() >= health,
                Component.literal("an archer with an empty quiver hurt something anyway"));
            helper.succeed();
        });
    }

    /**
     * A loosed arrow is seen loosed: the bow's release is the action the pet's watchers are told of, as its draw is. The
     * step is run by hand on a pet whose mind is not ticked, so that nothing else it might do is told of in between.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 40)
    public static void an_archer_that_looses_an_arrow_plays_the_release(GameTestHelper helper) {
        AbstractPet pet = stillArcher(helper);
        Zombie zombie = stillZombie(helper);
        pet.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, zombie);

        loose(pet, new Release(zombie.getUUID(), COOLDOWN_TICKS));

        helper.assertTrue(count(pet, Items.ARROW) == ARROWS - 1, Component.literal("the archer did not loose an arrow"));
        helper.assertTrue(pet.lastAction() == PetAction.BOW_RELEASE, Component.literal("the shot was told as " + pet.lastAction()));
        helper.succeed();
    }

    /** With no foe left to shoot at, the bow comes down with nothing loosed, and no shot is shown either. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 40)
    public static void an_archer_with_no_foe_left_plays_no_release(GameTestHelper helper) {
        AbstractPet pet = stillArcher(helper);
        Zombie zombie = stillZombie(helper);

        loose(pet, new Release(zombie.getUUID(), COOLDOWN_TICKS));

        helper.assertTrue(count(pet, Items.ARROW) == ARROWS, Component.literal("the archer loosed an arrow at no foe"));
        helper.assertTrue(pet.lastAction() == PetAction.NONE, Component.literal("with nothing loosed, " + pet.lastAction() + " was told"));
        helper.succeed();
    }

    /** An archer with a quiver whose mind is not ticked, so that nothing but the step at hand moves it. */
    private static AbstractPet stillArcher(GameTestHelper helper) {
        AbstractPet pet = holding(ownedPet(helper, new BlockPos(3, STAND, 4)), Items.BOW);
        pet.setNoAi(true);
        pet.pockets().stow(new ItemStack(Items.ARROW, ARROWS));
        return pet;
    }

    private static Zombie stillZombie(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(10, STAND, 4));
        zombie.setNoAi(true);
        return zombie;
    }

    /** Runs the release as the executor does: it begins, takes its one tick and lets go. */
    private static void loose(AbstractPet pet, Release release) {
        LiveHandle handle = new LiveHandle(pet);
        release.begin(handle);
        release.tick(handle);
        release.release(handle);
    }
}
