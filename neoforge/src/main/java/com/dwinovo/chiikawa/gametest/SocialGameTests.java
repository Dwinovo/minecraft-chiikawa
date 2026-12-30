package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.assertSaid;
import static com.dwinovo.chiikawa.gametest.GameTestKit.count;
import static com.dwinovo.chiikawa.gametest.GameTestKit.isLine;
import static com.dwinovo.chiikawa.gametest.GameTestKit.lastSaid;
import static com.dwinovo.chiikawa.gametest.GameTestKit.owned;
import static com.dwinovo.chiikawa.gametest.GameTestKit.player;
import static com.dwinovo.chiikawa.gametest.GameTestKit.quietYard;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.wild;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.anim.PetActivity;
import com.dwinovo.chiikawa.data.EpisodeData;
import com.dwinovo.chiikawa.data.PetTaskTypeData;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.entity.brain.errand.Outcome;
import com.dwinovo.chiikawa.entity.brain.errand.decide.DecisionLog;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.episode.Casting;
import com.dwinovo.chiikawa.episode.Encounter;
import com.dwinovo.chiikawa.episode.Episode;
import com.dwinovo.chiikawa.episode.EpisodeDefinition;
import com.dwinovo.chiikawa.episode.EpisodeDefinitions;
import com.dwinovo.chiikawa.episode.Episodes;
import com.dwinovo.chiikawa.episode.LedgerEntry;
import com.dwinovo.chiikawa.episode.RoleAction;
import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.music.MusicBoxSelection;
import com.dwinovo.chiikawa.music.ServerMusicLibrary;
import com.dwinovo.chiikawa.music.ServerMusicSystem;
import com.dwinovo.chiikawa.task.FinishedSlip;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Pets meeting pets: one walks over to another and the two play a little scene, then go
 * their own ways.
 *
 * <p>A pet only thinks of a scene now and then — each has a small chance every time it
 * looks around — so the cases hand the pet the idea themselves, exactly as its sensor
 * would, and watch what it does with it. Which scenes there are and who plays which part
 * comes from the generated data pack, the same files a player gets.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SocialGameTests {
    private static final String BATCH = "chiikawa_social";
    private static final String SAVED_BATCH = "chiikawa_social_saved";
    /** Long enough for every pet to have settled into pottering about. */
    private static final int SETTLE_TICKS = 20;
    /** Walking a few blocks, and a scene of a few seconds. */
    private static final int SCENE_TICKS = 400;
    /** How long a pet that should keep out of it is watched keeping out of it. */
    private static final int LEAVE_IT_TICKS = 100;
    /** How long the walk of a shipped scene may take, after which one for a visitor that is never coming is off. */
    private static final int WALK_TICKS = 300;
    /** A partner holding still shifts a little as it turns; this is more than that. */
    private static final double HELD_STILL = 1.5;
    /**
     * Importing a song, walking over, and the whole of the listening. Generous, because the
     * import runs off the server thread in its own time, and a test server does not wait
     * for it: it ticks as fast as it can in the meantime.
     */
    private static final int LISTEN_TICKS = 12000;
    /** The listening case's song: its file's name, which is also its title. */
    private static final String SONG = "chiikawa_gametest_busking";
    /** Longer than walking over and listening all the way through, so Hachiware is still playing after. */
    private static final int SONG_SECONDS = 50;

    /** The few seconds a pet that was turned down is held back from asking again. */
    private static final int TURNED_DOWN_REST_TICKS = 100;

    /** A scene cut off long before its walk would run out of time. */
    private static final int SHORT_SCENE = 60;

    /** How far a rest may have run down between being made and being looked at. */
    private static final int RUN_DOWN_TICKS = 20;

    private static final int STAND = 2;

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    @BeforeBatch(batch = SAVED_BATCH)
    public static void settleForSaving(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /**
     * Momonga goes over to Chiikawa, who stops, turns to it and waits — and while it
     * waits, nobody else can have it. Then both play their parts, and once the scene is
     * over Chiikawa is free again.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_pet_goes_over_and_the_one_it_visits_plays_along(GameTestHelper helper) {
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        // Another Momonga, told to sit so it never sets off itself, to ask whether it could.
        AbstractPet another = owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(8, STAND, 11));
        another.setPetDirective(PetDirective.STAY);
        AtomicReference<Vec3> waitingAt = new AtomicReference<>();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenWaitUntil(() -> {
                helper.assertTrue(reservedBy(chiikawa, momonga), Component.literal("Chiikawa was never asked"));
                helper.assertTrue(runs(chiikawa, ErrandIds.COOPERATE), Component.literal("Chiikawa did not stop to play along"));
                waitingAt.set(chiikawa.position());
            })
            .thenExecute(() -> helper.assertFalse(couldBeAsked(helper, EpisodeData.CLING, another, chiikawa),
                Component.literal("another pet could have Chiikawa while it waited for Momonga")))
            .thenWaitUntil(() -> {
                helper.assertTrue("cling".equals(momonga.getPerformance()), Component.literal("Momonga never clung on"));
                helper.assertTrue("clung_to".equals(chiikawa.getPerformance()), Component.literal("Chiikawa never played its part"));
            })
            .thenExecute(() -> helper.assertTrue(chiikawa.position().distanceTo(waitingAt.get()) < HELD_STILL,
                Component.literal("Chiikawa wandered off instead of waiting")))
            .thenWaitUntil(() -> helper.assertTrue(sceneOver(momonga, chiikawa), Component.literal("the scene never ended")))
            .thenExecute(() -> helper.assertFalse(
                engaged(chiikawa),
                Component.literal("Chiikawa was kept waiting after the scene")))
            .thenSucceed();
    }

    /**
     * A pet waits for a visitor only so long: one that never comes, and the partner goes
     * back to what it was doing.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SETTLE_TICKS + WALK_TICKS + 100)
    public static void a_partner_nobody_comes_for_goes_back_to_what_it_was_doing(GameTestHelper helper) {
        AbstractPet momonga = owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        momonga.setPetDirective(PetDirective.STAY);
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            // An episode that Momonga, told to sit, never goes over for.
            .thenExecute(() -> begin(helper, EpisodeData.CLING, scene(EpisodeData.CLING), momonga, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue(runs(chiikawa, ErrandIds.COOPERATE),
                Component.literal("Chiikawa did not wait for the pet it was told was coming")))
            .thenWaitUntil(() -> {
                helper.assertFalse(engaged(chiikawa),
                    Component.literal("the wait never ran out"));
                helper.assertFalse(runs(chiikawa, ErrandIds.COOPERATE), Component.literal("Chiikawa is still waiting for nobody"));
            })
            .thenSucceed();
    }

    /**
     * A pet that cannot get to its partner — here Chiikawa up on a walled-in pillar — gives
     * up when its time runs out, lets go of the partner, and leaves that scene with that
     * pet alone for a while.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS + 100)
    public static void a_pet_that_cannot_reach_its_partner_gives_up(GameTestHelper helper) {
        BlockPos perch = new BlockPos(10, STAND + 3, 8);
        for (int y = STAND; y < perch.getY(); y++) {
            helper.setBlock(new BlockPos(perch.getX(), y, perch.getZ()), Blocks.STONE);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    helper.setBlock(perch.offset(dx, 0, dz), Blocks.GLASS);
                    helper.setBlock(perch.offset(dx, 1, dz), Blocks.GLASS);
                }
            }
        }
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(7, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), perch);

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue(reservedBy(chiikawa, momonga), Component.literal("Chiikawa was never asked")))
            .thenWaitUntil(() -> {
                helper.assertFalse(engaged(chiikawa),
                    Component.literal("Momonga never let go of Chiikawa"));
                helper.assertFalse(momonga.getBrain().hasMemoryValue(InitMemory.ENCOUNTER.get()),
                    Component.literal("Momonga is still set on a pet it cannot reach"));
            })
            .thenExecute(() -> {
                helper.assertTrue(momonga.getPerformance().isEmpty(), Component.literal("Momonga played the scene through the glass"));
                helper.assertTrue(coolingDown(momonga, EpisodeData.CLING, chiikawa, helper),
                    Component.literal("Momonga would go straight back to try again"));
            })
            .thenSucceed();
    }

    /** Told to sit, a pet stays sitting, however much it would like to go and cling on. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SETTLE_TICKS + LEAVE_IT_TICKS + 20)
    public static void a_sitting_pet_does_not_go_visiting(GameTestHelper helper) {
        AbstractPet momonga = owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        momonga.setPetDirective(PetDirective.STAY);
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenExecuteFor(LEAVE_IT_TICKS, () -> {
                helper.assertTrue(runs(momonga, ErrandIds.STAY), Component.literal("a sitting pet got up"));
                helper.assertFalse(engaged(chiikawa),
                    Component.literal("a sitting pet asked another over"));
            })
            .thenSucceed();
    }

    /** Nor is a sitting pet somebody else's to take: it is left sitting. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SETTLE_TICKS + LEAVE_IT_TICKS + 20)
    public static void nobody_takes_a_sitting_pet_away(GameTestHelper helper) {
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = owned(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        chiikawa.setPetDirective(PetDirective.STAY);

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> helper.assertFalse(couldBeAsked(helper, EpisodeData.CLING, momonga, chiikawa),
                Component.literal("a sitting pet was up for a scene")))
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenExecuteFor(LEAVE_IT_TICKS, () -> {
                helper.assertTrue(runs(chiikawa, ErrandIds.STAY), Component.literal("a sitting pet was made to get up"));
                helper.assertFalse(engaged(chiikawa),
                    Component.literal("a sitting pet was asked over"));
                helper.assertTrue(momonga.getPerformance().isEmpty(), Component.literal("Momonga clung onto a sitting pet"));
            })
            .thenSucceed();
    }

    /**
     * Once two pets have played a scene, they leave that one alone for a while — though
     * the same pet may still play it with somebody else.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS + 200)
    public static void the_same_two_do_not_play_the_same_scene_again_straight_away(GameTestHelper helper) {
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        AtomicReference<AbstractPet> newcomer = new AtomicReference<>();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue("clung_to".equals(chiikawa.getPerformance()), Component.literal("the scene never began")))
            .thenWaitUntil(() -> helper.assertTrue(sceneOver(momonga, chiikawa), Component.literal("the scene never ended")))
            .thenExecute(() -> newcomer.set(wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(4, STAND, 11))))
            .thenExecute(() -> {
                helper.assertTrue(coolingDown(momonga, EpisodeData.CLING, chiikawa, helper),
                    Component.literal("Momonga does not remember having clung to Chiikawa"));
                helper.assertTrue(coolingDown(chiikawa, EpisodeData.CLING, momonga, helper),
                    Component.literal("Chiikawa does not remember having been clung to by Momonga"));
            })
            .thenWaitUntil(() -> {
                helper.assertTrue(runs(newcomer.get(), ErrandIds.WANDER), Component.literal("the newcomer never settled"));
                helper.assertFalse(couldBeAsked(helper, EpisodeData.CLING, momonga, chiikawa),
                    Component.literal("Momonga would cling to Chiikawa again at once"));
                helper.assertTrue(couldBeAsked(helper, EpisodeData.CLING, momonga, newcomer.get()),
                    Component.literal("Momonga would not cling to somebody new either"));
            })
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenExecuteFor(LEAVE_IT_TICKS, () -> helper.assertFalse(reservedBy(chiikawa, momonga),
                Component.literal("Momonga went back to Chiikawa for the same scene")))
            .thenSucceed();
    }

    /**
     * A pet that is turned down, or is never answered, has not played anything: it is held back from asking the same
     * pet only for a few seconds, so that it is not asking again in the very next breath, and not for the day that a
     * scene played rests the pair.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SETTLE_TICKS + 2 * SCENE_TICKS + TURNED_DOWN_REST_TICKS)
    public static void a_pet_turned_down_may_ask_again_in_a_few_seconds_and_not_a_day(GameTestHelper helper) {
        BlockPos start = new BlockPos(4, STAND, 8);
        BlockPos partnerAt = new BlockPos(8, STAND, 8);
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), start);
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), partnerAt);
        EpisodeDefinition cling = scene(EpisodeData.CLING);
        // Chiikawa is resting from Momonga's scene, so it says no to being asked, as a pet that has got busy since Momonga
        // thought of it would. From the start: Momonga's sensor may think of the scene itself while the pets settle, and
        // Chiikawa would play along with a Momonga that had not been turned down, and the case would wait for a refusal
        // that was never going to come.
        long now = helper.getLevel().getGameTime();
        Episodes.of(helper.getLevel()).rest(EpisodeData.CLING, chiikawa.getUUID(), momonga.getUUID(),
            now + cling.cooldownTicks(), now);

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            // Momonga, who knows nothing of that, sets off to ask, if it has not already.
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue(timesTurnedDown(momonga) == 1, Component.literal("Momonga was never turned down")))
            .thenExecute(() -> {
                long left = restLeft(momonga, EpisodeData.CLING, chiikawa, helper);
                helper.assertTrue(left > 0 && left <= TURNED_DOWN_REST_TICKS,
                    Component.literal("Momonga is held back from Chiikawa for " + left + " ticks, not the few seconds of a refusal"));
                helper.assertTrue(cling.cooldownTicks() > TURNED_DOWN_REST_TICKS * 10,
                    Component.literal("a day is not very different from a few seconds in this data pack"));
            })
            .thenIdle(TURNED_DOWN_REST_TICKS)
            .thenExecute(() -> {
                // Where the two have strolled to in the meantime is not the question; back where they were, with the idea
                // again, it asks, and is turned down a second time, which a pet held back for the day would not be.
                Vec3 back = helper.absoluteVec(Vec3.atBottomCenterOf(start));
                momonga.teleportTo(back.x, back.y, back.z);
                Vec3 there = helper.absoluteVec(Vec3.atBottomCenterOf(partnerAt));
                chiikawa.teleportTo(there.x, there.y, there.z);
                thinkOf(momonga, EpisodeData.CLING, chiikawa);
            })
            .thenWaitUntil(() -> helper.assertTrue(timesTurnedDown(momonga) == 2,
                Component.literal("Momonga did not ask Chiikawa again, " + restLeft(momonga, EpisodeData.CLING, chiikawa, helper)
                    + " ticks of rest left, " + momonga.distanceTo(chiikawa) + " blocks from it, which is "
                    + (couldBeAsked(helper, EpisodeData.CLING, momonga, chiikawa) ? "" : "not ") + "a partner for it, doing " + doing(momonga) + " and " + doing(chiikawa))))
            .thenSucceed();
    }

    /**
     * A scene that has begun rests the pair for its whole cooldown, though one of them is taken away a moment later:
     * the rest is made as the scene begins, and not left to however it is ended.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_scene_cut_short_after_it_began_rests_the_pair_for_its_whole_cooldown(GameTestHelper helper) {
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        long cooldown = scene(EpisodeData.CLING).cooldownTicks();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue("cling".equals(momonga.getPerformance())
                    && "clung_to".equals(chiikawa.getPerformance()), Component.literal("the scene never began")))
            .thenExecute(() -> PetMind.post(momonga, new Message.Moved("test")))
            .thenWaitUntil(() -> helper.assertTrue(sceneOver(momonga, chiikawa), Component.literal("the scene was never ended")))
            .thenExecute(() -> {
                helper.assertTrue(restLeft(momonga, EpisodeData.CLING, chiikawa, helper) > cooldown - RUN_DOWN_TICKS,
                    Component.literal("Momonga, who was taken away, rests from Chiikawa for only "
                        + restLeft(momonga, EpisodeData.CLING, chiikawa, helper) + " of the " + cooldown + " ticks"));
                helper.assertTrue(restLeft(chiikawa, EpisodeData.CLING, momonga, helper) > cooldown - RUN_DOWN_TICKS,
                    Component.literal("Chiikawa, who was left, rests from Momonga for only "
                        + restLeft(chiikawa, EpisodeData.CLING, momonga, helper) + " of the " + cooldown + " ticks"));
            })
            .thenSucceed();
    }

    /**
     * Rakko hands over something to eat out of its own backpack, and Chiikawa eats it there
     * and then: one fewer in Rakko's things, a little better for Chiikawa.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_treat_changes_hands_and_is_eaten(GameTestHelper helper) {
        AbstractPet rakko = wild(helper, InitEntity.RAKKO_PET.get(), new BlockPos(4, STAND, 8));
        rakko.getBackpack().setItem(AbstractPet.BAG_SLOT + 1, new ItemStack(Items.COOKIE, 2));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        chiikawa.setHealth(chiikawa.getMaxHealth() / 2);
        float hungry = chiikawa.getHealth();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(rakko, EpisodeData.TREAT, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue("eat".equals(chiikawa.getPerformance()), Component.literal("Chiikawa was never treated")))
            .thenWaitUntil(() -> helper.assertTrue(chiikawa.getHealth() > hungry, Component.literal("Chiikawa did not eat what it was given")))
            .thenExecute(() -> helper.assertTrue(count(rakko, Items.COOKIE) == 1, Component.literal("Rakko did not hand exactly one over")))
            .thenSucceed();
    }

    /**
     * Kurimanju only brings coffee to somebody fresh off a weeding slip, and whoever gets it
     * is keener on work for a while.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void coffee_goes_to_whoever_has_just_weeded(GameTestHelper helper) {
        AbstractPet kurimanju = wild(helper, InitEntity.KURIMANJU_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> {
                long now = helper.getLevel().getGameTime();
                helper.assertFalse(couldBeAsked(helper, EpisodeData.COFFEE, kurimanju, chiikawa),
                    Component.literal("coffee for somebody who has not been working"));
                chiikawa.getBrain().setMemory(InitMemory.LAST_FINISHED_SLIP.get(),
                    new FinishedSlip(PetTaskTypeData.WEEDING, now));
                thinkOf(kurimanju, EpisodeData.COFFEE, chiikawa);
            })
            .thenWaitUntil(() -> helper.assertTrue("drink".equals(chiikawa.getPerformance()),
                Component.literal("the coffee never came: " + state(kurimanju, chiikawa))))
            .thenWaitUntil(() -> helper.assertTrue(chiikawa.isEager(), Component.literal("the coffee did not perk Chiikawa up")))
            .thenSucceed();
    }

    /**
     * Nobody praises Momonga, so as it lets go it bursts into its fake tears and wants
     * comforting instead: the scene's closing beat. A batch of its own, in a hushed yard,
     * since what is being watched for is a line.
     */
    @GameTest(template = "floor16", batch = "chiikawa_social_turned_down", timeoutTicks = SCENE_TICKS)
    public static void momonga_let_go_unpraised_wants_comforting(GameTestHelper helper) {
        quietYard(helper, NOON);
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> {
                // This case checks the parting line. Bring the two back together after their initial stroll.
                momonga.snapTo(helper.absoluteVec(new Vec3(7.5, STAND, 8.5)));
                chiikawa.snapTo(helper.absoluteVec(new Vec3(8.5, STAND, 8.5)));
                thinkOf(momonga, EpisodeData.CLING, chiikawa);
            })
            .thenWaitUntil(() -> helper.assertTrue("clung_to".equals(chiikawa.getPerformance()),
                Component.literal("the scene never began: " + state(momonga, chiikawa))))
            .thenWaitUntil(() -> helper.assertTrue(sceneOver(momonga, chiikawa), Component.literal("the scene never ended")))
            .thenExecute(() -> assertSaid(helper, momonga, VoiceMoment.TURNED_DOWN))
            .thenSucceed();
    }

    /**
     * Hachiware busks a real song off its music box, and Chiikawa sits down by it to listen
     * and now and then claps along — with a word, which is what the case can hear: its
     * listening line said again after the one it sat down with. Once the scene is over it
     * gets up and Hachiware plays on.
     *
     * <p>The song is written into the test server's music folder the way a player adds one,
     * and imported like any other; it is silence, which is all the server ever looks at.
     */
    @GameTest(template = "floor16", batch = "chiikawa_social_listen", timeoutTicks = LISTEN_TICKS)
    public static void a_listener_sits_by_the_busker_and_claps_now_and_then(GameTestHelper helper) {
        quietYard(helper, NOON);
        ServerMusicLibrary library = ServerMusicSystem.library(helper.getLevel().getServer());
        GameTestKit.addSong(library, SONG, SONG_SECONDS);
        AtomicReference<AbstractPet> hachiware = new AtomicReference<>();
        AtomicReference<AbstractPet> chiikawa = new AtomicReference<>();
        AtomicLong satDown = new AtomicLong();

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(GameTestKit.readySong(library, SONG).isPresent(), Component.literal("the song was never imported")))
            .thenExecute(() -> {
                ItemStack box = new ItemStack(InitItems.MUSIC_BOX.get());
                box.set(InitDataComponents.MUSIC_BOX_SELECTION.get(),
                    new MusicBoxSelection(GameTestKit.readySong(library, SONG).orElseThrow().trackId(), SONG, 0));
                // Somebody's, and let loose: playing is work, which a wild pet does not do.
                AbstractPet busker = owned(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(8, STAND, 8));
                busker.setItemSlot(EquipmentSlot.MAINHAND, box);
                hachiware.set(busker);
                chiikawa.set(wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(3, STAND, 8)));
            })
            .thenWaitUntil(() -> helper.assertTrue(hachiware.get().getActivity() == PetActivity.PLAY_GUITAR,
                Component.literal("Hachiware never started playing")))
            .thenExecute(() -> thinkOf(chiikawa.get(), EpisodeData.LISTEN_TO_MUSIC, hachiware.get()))
            .thenWaitUntil(() -> {
                helper.assertTrue("sit".equals(chiikawa.get().getPerformance()), Component.literal("Chiikawa never sat down to listen"));
                satDown.set(helper.getLevel().getGameTime());
            })
            .thenWaitUntil(() -> helper.assertTrue(lastSaid(chiikawa.get())
                    .filter(said -> said.gameTime() > satDown.get())
                    .filter(said -> isLine(chiikawa.get(), VoiceMoment.LISTEN, said.line()))
                    .isPresent(),
                Component.literal("Chiikawa never clapped along")))
            .thenWaitUntil(() -> helper.assertTrue(chiikawa.get().getPerformance().isEmpty()
                    && !chiikawa.get().getBrain().hasMemoryValue(InitMemory.ENCOUNTER.get()),
                Component.literal("Chiikawa never got up again")))
            .thenExecute(() -> helper.assertTrue(hachiware.get().getActivity() == PetActivity.PLAY_GUITAR,
                Component.literal("the audience leaving stopped the music")))
            .thenSucceed();
    }

    /**
     * Someone whose game cannot take the mod's packets stands right by the busker: the song
     * goes on, and nothing is sent to them — the stand-in player a case makes is just such
     * a game.
     */
    @GameTest(template = "floor16", batch = "chiikawa_social_listen", timeoutTicks = LISTEN_TICKS)
    public static void the_busker_plays_on_beside_a_game_that_cannot_hear_it(GameTestHelper helper) {
        quietYard(helper, NOON);
        ServerMusicLibrary library = ServerMusicSystem.library(helper.getLevel().getServer());
        GameTestKit.addSong(library, SONG, SONG_SECONDS);
        AtomicReference<AbstractPet> hachiware = new AtomicReference<>();
        AtomicLong started = new AtomicLong();

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(GameTestKit.readySong(library, SONG).isPresent(), Component.literal("the song was never imported")))
            .thenExecute(() -> {
                ServerPlayer bystander = player(helper);
                bystander.snapTo(helper.absoluteVec(new Vec3(9.5, STAND, 8.5)));
                ItemStack box = new ItemStack(InitItems.MUSIC_BOX.get());
                box.set(InitDataComponents.MUSIC_BOX_SELECTION.get(),
                    new MusicBoxSelection(GameTestKit.readySong(library, SONG).orElseThrow().trackId(), SONG, 0));
                AbstractPet busker = owned(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(8, STAND, 8));
                busker.setItemSlot(EquipmentSlot.MAINHAND, box);
                hachiware.set(busker);
            })
            .thenWaitUntil(() -> {
                helper.assertTrue(hachiware.get().getActivity() == PetActivity.PLAY_GUITAR, Component.literal("Hachiware never started playing"));
                started.set(helper.getLevel().getGameTime());
            })
            .thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() - started.get() >= 40,
                Component.literal("the song has not been playing a while yet")))
            .thenExecute(() -> helper.assertTrue(hachiware.get().getActivity() == PetActivity.PLAY_GUITAR,
                Component.literal("the music stopped with somebody standing by")))
            .thenSucceed();
    }

    /** Rakko and Kurimanju listen without a fuss: their part has no clapping in it. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 20)
    public static void rakko_and_kurimanju_listen_without_clapping(GameTestHelper helper) {
        RoleAction listen = scene(EpisodeData.LISTEN_TO_MUSIC).stages().get(1).actionOf("listener");
        for (EntityType<?> composed : List.of(InitEntity.RAKKO_PET.get(), InitEntity.KURIMANJU_PET.get())) {
            RoleAction.Acting part = listen.actingOf(composed.builtInRegistryHolder()).orElseThrow();
            helper.assertTrue(part.nowAndThen().isEmpty(), Component.literal(composed.toShortString() + " claps along"));
        }
        helper.assertTrue(listen.actingOf(InitEntity.CHIIKAWA_PET.get().builtInRegistryHolder()).orElseThrow()
            .nowAndThen().isPresent(), Component.literal("nobody claps at all"));
        helper.succeed();
    }

    /** A treat is only lent until it is eaten: a scene cut short before then leaves it with the one who brought it. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_treat_not_yet_eaten_goes_back_when_the_scene_is_cut_short(GameTestHelper helper) {
        AbstractPet rakko = wild(helper, InitEntity.RAKKO_PET.get(), new BlockPos(4, STAND, 8));
        rakko.getBackpack().setItem(AbstractPet.BAG_SLOT + 1, new ItemStack(Items.COOKIE, 2));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        chiikawa.setHealth(chiikawa.getMaxHealth() / 2);
        float hungry = chiikawa.getHealth();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(rakko, EpisodeData.TREAT, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue("eat".equals(chiikawa.getPerformance())
                && count(rakko, Items.COOKIE) == 1, Component.literal("nothing was ever handed over")))
            .thenExecute(() -> PetMind.post(chiikawa, new Message.Moved("test")))
            .thenWaitUntil(() -> helper.assertTrue(count(rakko, Items.COOKIE) == 2, Component.literal("the treat did not go back to Rakko")))
            .thenExecute(() -> helper.assertTrue(chiikawa.getHealth() == hungry, Component.literal("Chiikawa ate it all the same")))
            .thenSucceed();
    }

    /** A pet that is gone takes the scene with it, and what was lent for it goes back. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_scene_whose_pet_is_removed_is_off_and_puts_back_what_it_lent(GameTestHelper helper) {
        AbstractPet rakko = wild(helper, InitEntity.RAKKO_PET.get(), new BlockPos(4, STAND, 8));
        rakko.getBackpack().setItem(AbstractPet.BAG_SLOT + 1, new ItemStack(Items.COOKIE, 2));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        AtomicReference<UUID> played = new AtomicReference<>();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(rakko, EpisodeData.TREAT, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue("eat".equals(chiikawa.getPerformance())
                && count(rakko, Items.COOKIE) == 1, Component.literal("nothing was ever handed over")))
            .thenExecute(() -> {
                played.set(episodeOf(rakko));
                chiikawa.discard();
            })
            .thenWaitUntil(() -> {
                helper.assertTrue(Episodes.of(helper.getLevel()).running(played.get()).isEmpty(), Component.literal("the scene went on"));
                helper.assertTrue(count(rakko, Items.COOKIE) == 2, Component.literal("the treat did not go back to Rakko"));
                helper.assertTrue(rakko.getPerformance().isEmpty() && !engaged(rakko), Component.literal("Rakko plays on by itself"));
            })
            .thenSucceed();
    }

    /** However it stalls, a scene is called off once it has lasted as long as it may. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_scene_that_lasts_too_long_is_called_off(GameTestHelper helper) {
        AbstractPet momonga = owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        momonga.setPetDirective(PetDirective.STAY);
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        EpisodeDefinition cling = scene(EpisodeData.CLING);
        EpisodeDefinition brief = new EpisodeDefinition(cling.trigger(), cling.roles(), cling.stages(), SHORT_SCENE,
            cling.cooldownTicks(), cling.retryTicks());
        AtomicReference<UUID> played = new AtomicReference<>();
        AtomicLong began = new AtomicLong();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> {
                Episode episode = begin(helper, EpisodeData.CLING, brief, momonga, chiikawa);
                episode.record(new LedgerEntry.Handed(momonga.getUUID(), chiikawa.getUUID(), new ItemStack(Items.COOKIE)));
                played.set(episode.id());
                began.set(helper.getLevel().getGameTime());
            })
            .thenWaitUntil(() -> helper.assertTrue(engaged(chiikawa), Component.literal("Chiikawa was never asked")))
            .thenWaitUntil(() -> {
                helper.assertTrue(Episodes.of(helper.getLevel()).running(played.get()).isEmpty(), Component.literal("it is still on"));
                helper.assertFalse(engaged(chiikawa), Component.literal("Chiikawa is still waiting"));
                helper.assertTrue(count(momonga, Items.COOKIE) == 1, Component.literal("what was lent did not go back"));
            })
            .thenExecute(() -> helper.assertTrue(helper.getLevel().getGameTime() - began.get() < WALK_TICKS,
                Component.literal("it was the walk that ran out of time, not the scene")))
            .thenSucceed();
    }

    /**
     * The world saved and loaded in the middle of a scene: the pets take their places again and play it to the end, and
     * the rest it leaves is still there after another save and load. A batch of its own, since it swaps the level's
     * episodes for the ones read back.
     */
    @GameTest(template = "floor16", batch = SAVED_BATCH, timeoutTicks = SCENE_TICKS)
    public static void a_scene_and_its_rest_survive_the_world_being_saved(GameTestHelper helper) {
        AbstractPet momonga = wild(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        AtomicReference<UUID> played = new AtomicReference<>();

        helper.startSequence()
            .thenIdle(SETTLE_TICKS)
            .thenExecute(() -> thinkOf(momonga, EpisodeData.CLING, chiikawa))
            .thenWaitUntil(() -> helper.assertTrue("clung_to".equals(chiikawa.getPerformance()), Component.literal("the scene never began")))
            .thenExecute(() -> {
                played.set(episodeOf(momonga));
                reload(helper.getLevel());
            })
            .thenIdle(5)
            .thenExecute(() -> helper.assertTrue(Episodes.of(helper.getLevel()).running(played.get()).isPresent(),
                Component.literal("the scene did not survive")))
            .thenWaitUntil(() -> helper.assertTrue(sceneOver(momonga, chiikawa) && !engaged(chiikawa),
                Component.literal("the scene never ended")))
            .thenExecute(() -> {
                reload(helper.getLevel());
                helper.assertTrue(restLeft(momonga, EpisodeData.CLING, chiikawa, helper)
                    > scene(EpisodeData.CLING).cooldownTicks() - SCENE_TICKS, Component.literal("the rest was lost"));
            })
            .thenSucceed();
    }

    /** Puts the level's episodes through a save and a load. */
    private static void reload(ServerLevel level) {
        RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag saved = Episodes.CODEC.encodeStart(ops, Episodes.of(level)).getOrThrow();
        level.getDataStorage().set(Episodes.TYPE, Episodes.CODEC.parse(ops, saved).getOrThrow());
    }

    /**
     * Gives a pet the idea its sensor would have had: this scene, with this partner. A pet
     * that has already set off on it by itself is left to get on with it.
     */
    private static void thinkOf(AbstractPet pet, ResourceLocation id, AbstractPet partner) {
        if (pet.getMind().errands().isOn(ErrandIds.SOCIALIZE)) {
            return;
        }
        EpisodeDefinition definition = scene(id);
        pet.getBrain().setMemory(InitMemory.ENCOUNTER.get(), new Encounter(id, definition, castOf(definition, pet, partner)));
    }

    /** Sets the episode going as if the first pet had taken up the lead, which only asks the other. */
    private static Episode begin(GameTestHelper helper, ResourceLocation id, EpisodeDefinition definition, AbstractPet lead,
            AbstractPet partner) {
        return Episodes.of(helper.getLevel()).begin(id, definition, castOf(definition, lead, partner),
            definition.trigger().lead());
    }

    /** @return the two pets in the roles of a scene of two */
    private static Map<String, AbstractPet> castOf(EpisodeDefinition definition, AbstractPet lead, AbstractPet partner) {
        Map<String, AbstractPet> cast = new LinkedHashMap<>();
        cast.put(definition.trigger().lead(), lead);
        cast.put(otherRole(definition), partner);
        return cast;
    }

    private static String otherRole(EpisodeDefinition definition) {
        return definition.roles().keySet().stream().filter(role -> !role.equals(definition.trigger().lead()))
            .findFirst().orElseThrow();
    }

    private static EpisodeDefinition scene(ResourceLocation id) {
        EpisodeDefinition definition = EpisodeDefinitions.all().get(id);
        if (definition == null) {
            throw new AssertionError("the data pack has no " + id);
        }
        return definition;
    }

    /** @return whether the pet would be taken for the other role of the scene, were the lead to think of it now */
    private static boolean couldBeAsked(GameTestHelper helper, ResourceLocation id, AbstractPet lead, AbstractPet candidate) {
        EpisodeDefinition definition = scene(id);
        return Casting.rank(id, definition, otherRole(definition), lead, candidate, helper.getLevel().getGameTime())
            .isPresent();
    }

    /** Both have stopped playing, and the one that came over has let the idea go. */
    private static boolean sceneOver(AbstractPet pet, AbstractPet partner) {
        return pet.getPerformance().isEmpty() && partner.getPerformance().isEmpty()
            && !pet.getBrain().hasMemoryValue(InitMemory.ENCOUNTER.get());
    }

    private static boolean reservedBy(AbstractPet partner, AbstractPet pet) {
        return partner.getMind().errands().seat()
            .flatMap(seat -> Episodes.of((ServerLevel) partner.level()).running(seat.episode()))
            .filter(episode -> episode.casts(episode.definition().trigger().lead(), pet.getUUID()))
            .isPresent();
    }

    /** Said yes to somebody and not yet let go of. */
    private static boolean engaged(AbstractPet pet) {
        return pet.getMind().errands().seat().isPresent();
    }

    private static UUID episodeOf(AbstractPet pet) {
        return pet.getMind().errands().seat().orElseThrow().episode();
    }

    private static boolean runs(AbstractPet pet, ResourceLocation intent) {
        return pet.getIntent().filter(intent::equals).isPresent();
    }

    /** @return how long the pet has left of resting from this scene with that pet, 0 for none */
    private static long restLeft(AbstractPet pet, ResourceLocation id, AbstractPet other, GameTestHelper helper) {
        return Episodes.of(helper.getLevel()).restLeft(id, pet.getUUID(), other.getUUID(), helper.getLevel().getGameTime());
    }

    /** @return what the pet is on, for a case to say what it found */
    private static String doing(AbstractPet pet) {
        return pet.getIntent().map(ResourceLocation::getPath).orElse("nothing");
    }

    /** @return where a scene that never began got to, for a case to say what it found */
    private static String state(AbstractPet pet, AbstractPet partner) {
        return doing(pet) + " (" + pet.getPerformance() + ", "
            + pet.getBrain().getMemory(InitMemory.ENCOUNTER.get()).map(plan -> "with an idea").orElse("no idea")
            + ") and " + doing(partner) + " (" + partner.getPerformance() + "), "
            + String.format("%.1f", pet.distanceTo(partner)) + " blocks apart at day time " + pet.level().getDayTime()
            + ", after " + pet.getMind().log().entries() + " and " + partner.getMind().log().entries();
    }

    /** @return how many times the pet has gone over to ask another to play and been told no */
    private static long timesTurnedDown(AbstractPet pet) {
        return pet.getMind().log().entries().stream().filter(entry -> entry instanceof DecisionLog.Ended ended
            && ended.errand().equals(ErrandIds.SOCIALIZE) && ended.outcome() instanceof Outcome.GaveUp gaveUp
            && gaveUp.reason().equals("declined")).count();
    }

    private static boolean coolingDown(AbstractPet pet, ResourceLocation id, AbstractPet other, GameTestHelper helper) {
        return restLeft(pet, id, other, helper) > 0;
    }
}
