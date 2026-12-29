package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.addSong;
import static com.dwinovo.chiikawa.gametest.GameTestKit.player;
import static com.dwinovo.chiikawa.gametest.GameTestKit.readySong;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.PetRecall;
import com.dwinovo.chiikawa.fleeting.FleetingFriend;
import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.music.MusicBoxSelection;
import com.dwinovo.chiikawa.music.ServerMusicLibrary;
import com.dwinovo.chiikawa.music.ServerMusicSystem;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The ice pop and the fleeting friends that come out of a Hachiware that eats it (design 0.1.6, section 5). The split
 * is the generated data pack's, the file a player gets.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FleetingGameTests {
    private static final String BATCH = "chiikawa_fleeting";
    private static final String MUSIC_BATCH = "chiikawa_fleeting_music";
    private static final String DAWN_BATCH = "chiikawa_fleeting_dawn";
    private static final String SLEEP_BATCH = "chiikawa_fleeting_sleep";
    private static final int STAND = 2;
    private static final BlockPos HERE = new BlockPos(5, STAND, 5);
    /** A moment for what was done to have happened. */
    private static final int SOON = 10;
    /** Longer than a creature takes to die and be gone. */
    private static final int DIED = 40;
    /** Longer than friends just out are beyond the reach of feelings. */
    private static final int SETTLED = 50;
    /** More ice pops than it takes for a split's chance to come up, or to miss: at a fifth, never in this many. */
    private static final int ROLLS = 100;
    /** A song is imported off the server thread, in its own time, while a test server ticks as fast as it can. */
    private static final int IMPORT_TICKS = 100000;
    private static final String SONG = "chiikawa_gametest_fleeting";
    /** A few seconds short of sunrise. */
    private static final long BEFORE_SUNRISE = 23800L;

    private static final String JOY = "hachiware_joy";
    private static final String ANGER = "hachiware_anger";
    private static final String SORROW = "hachiware_sorrow";
    private static final String FUN = "hachiware_fun";
    private static final Set<String> ALL = Set.of(JOY, ANGER, SORROW, FUN);
    /** The dye each leaves. */
    private static final Map<String, Item> DYES =
        Map.of(JOY, Items.YELLOW_DYE, ANGER, Items.RED_DYE, SORROW, Items.LIGHT_BLUE_DYE, FUN, Items.LIME_DYE);

    private FleetingGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    @BeforeBatch(batch = MUSIC_BATCH)
    public static void settleForMusic(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    @BeforeBatch(batch = DAWN_BATCH)
    public static void settleBeforeSunrise(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, BEFORE_SUNRISE);
    }

    @BeforeBatch(batch = SLEEP_BATCH)
    public static void settleToSleep(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /** Fed ice pops by its owner, Hachiware splits into four friends; more while they are about bring none. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 100)
    public static void hachiware_splits_into_four_friends_once(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);
        assertFriends(helper, hachiware, ALL);
        Set<UUID> first = ids(helper, hachiware);

        helper.runAfterDelay(SOON, () -> {
            for (int i = 0; i < ROLLS; i++) {
                feedIcePop(helper, hachiware, owner);
            }
            helper.assertTrue(ids(helper, hachiware).equals(first), Component.literal("more ice pops made new friends"));
            helper.succeed();
        });
    }

    /** Most ice pops are only a snack: one that does not come up brings nobody at all. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 100)
    public static void an_ice_pop_splits_only_some_of_the_time(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        int splits = 0;
        for (int i = 0; i < ROLLS; i++) {
            feedIcePop(helper, hachiware, owner);
            List<? extends FleetingFriend> out = friends(helper, hachiware);
            helper.assertTrue(out.isEmpty() || out.size() == ALL.size(), Component.literal(out.size() + " friends came out at once"));
            splits += out.isEmpty() ? 0 : 1;
            out.forEach(FleetingFriend::discard);
        }
        helper.assertTrue(splits > 0 && splits < ROLLS, Component.literal(splits + " of " + ROLLS + " ice pops split it"));
        helper.succeed();
    }

    /** To any other pet, and to a player, it is just an ice pop. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 100)
    public static void nobody_else_splits(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet usagi = still(helper, InitEntity.USAGI_PET.get(), owner);
        for (int i = 0; i < ROLLS; i++) {
            feedIcePop(helper, usagi, owner);
        }
        new ItemStack(InitItems.ICE_POP.get()).finishUsingItem(helper.getLevel(), owner);

        helper.runAfterDelay(SOON, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(FleetingFriend.class, helper.getBounds()).isEmpty(),
                Component.literal("friends came of an ice pop that was not Hachiware's"));
            helper.succeed();
        });
    }

    /**
     * Each feeling Hachiware shows, by what it goes through, takes back its own friend and leaves its dye, though not one
     * that has only just come out.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 200)
    public static void a_feeling_takes_back_its_own_friend(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(9, STAND, 9));
        hachiware.doHurtTarget(helper.getLevel(), pig);
        assertFriends(helper, hachiware, ALL);

        helper.startSequence()
            .thenExecuteAfter(SETTLED, () -> {
                hachiware.hurt(helper.getLevel().damageSources().generic(), 1.0F);
                assertFriends(helper, hachiware, Set.of(JOY, ANGER, FUN));
            })
            .thenExecuteAfter(SOON, () -> {
                assertDyes(helper, Set.of(SORROW));
                hachiware.doHurtTarget(helper.getLevel(), pig);
                assertFriends(helper, hachiware, Set.of(JOY, FUN));
            })
            .thenExecuteAfter(SOON, () -> {
                assertDyes(helper, Set.of(SORROW, ANGER));
                // Hurt a moment ago, so the snack is something to be glad of.
                feed(helper, hachiware, owner, Items.COOKIE);
                assertFriends(helper, hachiware, Set.of(FUN));
            })
            .thenExecuteAfter(SOON, () -> assertDyes(helper, Set.of(SORROW, ANGER, JOY)))
            .thenSucceed();
    }

    /** Given a music box, Hachiware plays: that is fun, and the friend that is its fun goes back. */
    @GameTest(template = "floor16", batch = MUSIC_BATCH, timeoutTicks = IMPORT_TICKS)
    public static void playing_music_takes_back_the_fun_one(GameTestHelper helper) {
        ServerMusicLibrary library = ServerMusicSystem.library(helper.getLevel().getServer());
        addSong(library, SONG, 1);
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(readySong(library, SONG).isPresent(), Component.literal("the song was never imported")))
            .thenExecute(() -> split(helper, hachiware, owner))
            .thenExecuteAfter(SETTLED, () -> {
                assertFriends(helper, hachiware, ALL);
                ItemStack box = new ItemStack(InitItems.MUSIC_BOX.get());
                box.set(InitDataComponents.MUSIC_BOX_SELECTION.get(),
                    new MusicBoxSelection(readySong(library, SONG).orElseThrow().trackId(), SONG, 1));
                hachiware.setItemSlot(EquipmentSlot.MAINHAND, box);
                // A pet at heel does no work, and playing is work.
                hachiware.setPetDirective(PetDirective.FREE);
                hachiware.setNoAi(false);
            })
            .thenWaitUntil(() -> {
                assertFriends(helper, hachiware, Set.of(JOY, ANGER, SORROW));
                assertDyes(helper, Set.of(FUN));
            })
            .thenSucceed();
    }

    /** Killed, a friend leaves its dye, the once. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 200)
    public static void a_friend_killed_leaves_its_dye(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);

        helper.startSequence()
            .thenExecuteAfter(SOON, () -> friends(helper, hachiware).stream().filter(friend -> name(friend).equals(ANGER))
                .forEach(friend -> friend.hurt(helper.getLevel().damageSources().generic(), 100.0F)))
            .thenExecuteAfter(DIED, () -> {
                assertFriends(helper, hachiware, Set.of(JOY, SORROW, FUN));
                assertDyes(helper, Set.of(ANGER));
            })
            .thenSucceed();
    }

    /** With Hachiware dead, all four are gone. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 200)
    public static void the_friends_go_when_hachiware_dies(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);

        helper.startSequence()
            .thenExecuteAfter(SOON, () -> hachiware.hurt(helper.getLevel().damageSources().generic(), 100.0F))
            .thenExecuteAfter(SOON, () -> {
                assertFriends(helper, hachiware, Set.of());
                assertDyes(helper, ALL);
            })
            .thenSucceed();
    }

    /** Called away to its owner across the field, Hachiware leaves the friends behind, and they are gone. */
    @GameTest(template = "floor32", batch = BATCH, timeoutTicks = 200)
    public static void the_friends_go_when_hachiware_is_called_away(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);
        BlockPos yonder = helper.absolutePos(new BlockPos(30, STAND, 30));

        helper.startSequence()
            .thenExecuteAfter(SOON, () -> {
                assertFriends(helper, hachiware, ALL);
                // The bell at once: left far off, a pet at heel is soon called over without it.
                owner.teleportTo(yonder.getX() + 0.5, yonder.getY(), yonder.getZ() + 0.5);
                PetRecall.ring(owner);
            })
            .thenExecuteAfter(SOON, () -> assertFriends(helper, hachiware, Set.of()))
            .thenSucceed();
    }

    /** At the next sunrise they are gone, however short a while they had. */
    @GameTest(template = "floor16", batch = DAWN_BATCH, timeoutTicks = 400)
    public static void the_friends_go_at_sunrise(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);

        helper.startSequence()
            .thenExecuteAfter(SOON, () -> assertFriends(helper, hachiware, ALL))
            .thenWaitUntil(() -> assertFriends(helper, hachiware, Set.of()))
            .thenExecute(() -> assertDyes(helper, ALL))
            .thenSucceed();
    }

    /** Slept through, the night takes them: the day time goes on to the morning, as it does when everyone has slept. */
    @GameTest(template = "floor16", batch = SLEEP_BATCH, timeoutTicks = 100)
    public static void the_friends_do_not_last_past_a_night_slept_through(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);
        ServerLevel level = helper.getLevel();

        helper.startSequence()
            .thenExecuteAfter(SOON, () -> {
                assertFriends(helper, hachiware, ALL);
                level.setDayTime((level.getDayTime() / 24000L + 1L) * 24000L);
            })
            .thenExecuteAfter(SOON, () -> {
                assertFriends(helper, hachiware, Set.of());
                assertDyes(helper, ALL);
            })
            .thenSucceed();
    }

    /** Saved and loaded, the friends are as they were: still Hachiware's, following it, and taken back by its feelings. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 600)
    public static void loaded_friends_still_follow_their_hachiware(GameTestHelper helper) {
        Player owner = player(helper);
        AbstractPet hachiware = still(helper, InitEntity.HACHIWARE_PET.get(), owner);
        split(helper, hachiware, owner);
        BlockPos there = helper.absolutePos(new BlockPos(13, STAND, 13));

        helper.startSequence()
            .thenExecuteAfter(SOON, () -> {
                for (FleetingFriend friend : friends(helper, hachiware)) {
                    TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                        helper.getLevel().registryAccess());
                    helper.assertTrue(friend.save(saved), Component.literal("a friend would not be saved"));
                    friend.discard();
                    FleetingFriend loaded = (FleetingFriend) EntityType.create(GameTestKit.read(helper, saved.buildResult()),
                        helper.getLevel(), EntitySpawnReason.LOAD).orElseThrow();
                    // The one it was saved from is only removed at the end of the tick, and a level takes no second of one id.
                    loaded.setUUID(UUID.randomUUID());
                    helper.assertTrue(helper.getLevel().addFreshEntity(loaded), Component.literal("a loaded friend was not added"));
                }
                hachiware.teleportTo(there.getX() + 0.5, there.getY(), there.getZ() + 0.5);
            })
            .thenExecuteAfter(SOON, () -> assertFriends(helper, hachiware, ALL))
            .thenWaitUntil(() -> friends(helper, hachiware).forEach(friend -> helper.assertTrue(
                friend.distanceTo(hachiware) < 4.5, Component.literal("a loaded friend did not come after its Hachiware"))))
            .thenExecuteAfter(SETTLED, () -> {
                hachiware.hurt(helper.getLevel().damageSources().generic(), 1.0F);
                assertFriends(helper, hachiware, Set.of(JOY, ANGER, FUN));
            })
            .thenSucceed();
    }

    /**
     * @return a tamed pet that does nothing of its own accord, so that only what a case does to it happens to it, its
     *     owner at its side: one left far off would have it called over
     */
    private static AbstractPet still(GameTestHelper helper, EntityType<? extends AbstractPet> type, Player owner) {
        AbstractPet pet = GameTestKit.pet(helper, type, HERE, false);
        pet.tame(owner);
        pet.setNoAi(true);
        owner.teleportTo(pet.getX() + 1.0, pet.getY(), pet.getZ());
        return pet;
    }

    private static void feedIcePop(GameTestHelper helper, AbstractPet pet, Player owner) {
        feed(helper, pet, owner, InitItems.ICE_POP.get());
    }

    /** Feeds it ice pops until one splits it. */
    private static void split(GameTestHelper helper, AbstractPet pet, Player owner) {
        for (int i = 0; i < ROLLS && friends(helper, pet).isEmpty(); i++) {
            feedIcePop(helper, pet, owner);
        }
        helper.assertTrue(!friends(helper, pet).isEmpty(), Component.literal("no ice pop split the pet"));
    }

    private static void feed(GameTestHelper helper, AbstractPet pet, Player owner, Item food) {
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food));
        helper.assertTrue(pet.mobInteract(owner, InteractionHand.MAIN_HAND).consumesAction(), Component.literal("the pet would not be fed"));
    }

    private static List<? extends FleetingFriend> friends(GameTestHelper helper, AbstractPet pet) {
        return FleetingFriend.of(helper.getLevel(), pet.getUUID());
    }

    private static Set<UUID> ids(GameTestHelper helper, AbstractPet pet) {
        return friends(helper, pet).stream().map(FleetingFriend::getUUID).collect(Collectors.toSet());
    }

    private static String name(FleetingFriend friend) {
        return friend.model().orElseThrow().getPath();
    }

    private static void assertFriends(GameTestHelper helper, AbstractPet pet, Set<String> expected) {
        List<String> about = friends(helper, pet).stream().map(FleetingGameTests::name).sorted().toList();
        helper.assertTrue(about.equals(expected.stream().sorted().toList()),
            Component.literal("the friends about are " + about + ", not " + expected));
    }

    /** That exactly one dye of each of these friends lies about, and none of the others'. */
    private static void assertDyes(GameTestHelper helper, Set<String> gone) {
        List<ItemEntity> lying = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0));
        DYES.forEach((friend, dye) -> {
            int found = lying.stream().map(ItemEntity::getItem).filter(stack -> stack.is(dye)).mapToInt(ItemStack::getCount).sum();
            int expected = gone.contains(friend) ? 1 : 0;
            helper.assertTrue(found == expected, Component.literal(found + " of " + friend + "'s dye lie about, not " + expected));
        });
    }
}
