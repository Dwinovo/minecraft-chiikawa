package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.assertSaid;
import static com.dwinovo.chiikawa.gametest.GameTestKit.carries;
import static com.dwinovo.chiikawa.gametest.GameTestKit.count;
import static com.dwinovo.chiikawa.gametest.GameTestKit.lastSaid;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.wild;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.QualificationData;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.init.InitBlocks;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.qualification.ExamStage;
import com.dwinovo.chiikawa.qualification.Licence;
import com.dwinovo.chiikawa.shop.Wallet;
import com.dwinovo.chiikawa.voice.PetSpeech;
import com.dwinovo.chiikawa.voice.PetVoices;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The ribbon cookie's episode, which a Hachiware passing its weeding exam sets off: Chiikawa's present, and the ribbon it
 * leaves. The episode is the generated data pack's, the file a player gets.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RibbonGameTests {
    // Each case is about who is cast, so each has a batch of its own: no other case's Chiikawa stands within notice.
    private static final String RIBBON_BATCH = "chiikawa_ribbon";
    private static final String NO_GIVER_BATCH = "chiikawa_ribbon_no_giver";
    private static final String CUT_BATCH = "chiikawa_ribbon_cut";
    private static final String LINES_BATCH = "chiikawa_ribbon_lines";

    private static final int STAND = 2;
    private static final int WAGES = 8;
    /** Long enough to cast the episode, buy the cookie, walk over and have it eaten. */
    private static final int EPISODE_TICKS = 2000;
    private static final int NO_GIVER_TICKS = 1200;
    /** Long enough for a pet's senses to have taken in the yard several times over. */
    private static final int SENSED_TICKS = 100;
    /** How often the chance of an episode is rolled: at a half, it never comes up once in this many. */
    private static final int ROLLS = 40;
    private static final long EXAM_DAY = 3L;
    /** How far round a case the pets that earlier batches left behind are cleared away: further than any notices. */
    private static final double CLEARED = 48.0;

    private RibbonGameTests() {
    }

    @BeforeBatch(batch = RIBBON_BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    @BeforeBatch(batch = NO_GIVER_BATCH)
    public static void settleForNoGiver(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    @BeforeBatch(batch = LINES_BATCH)
    public static void settleForTheLines(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    @BeforeBatch(batch = CUT_BATCH)
    public static void settleForACutRibbon(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /**
     * Hachiware passes its weeding exam with Chiikawa about: Chiikawa buys a ribbon cookie out of its own money and takes
     * it over, and Hachiware eats it and is left the blue ribbon.
     */
    @GameTest(template = "floor16", batch = RIBBON_BATCH, timeoutTicks = EPISODE_TICKS)
    public static void chiikawa_buys_a_ribbon_cookie_and_hachiware_gets_the_ribbon(GameTestHelper helper) {
        clearPetsAway(helper);
        AbstractPet hachiware = wild(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = chiikawaWithWages(helper, new BlockPos(9, STAND, 8));

        helper.startSequence()
            .thenWaitUntil(() -> {
                passWeeding(helper, hachiware);
                helper.assertTrue(engaged(hachiware), "nothing came of the exam");
            })
            .thenWaitUntil(() -> helper.assertTrue(carries(hachiware, InitItems.BLUE_RIBBON.get()),
                "Hachiware never got its ribbon"))
            .thenExecute(() -> {
                helper.assertTrue(Wallet.count(chiikawa.getBackpack()) < WAGES, "the cookie cost Chiikawa nothing");
                helper.assertTrue(count(chiikawa, InitItems.RIBBON_COOKIE.get()) == 0
                    && count(hachiware, InitItems.RIBBON_COOKIE.get()) == 0, "the cookie was not eaten");
                helper.assertTrue(!carries(chiikawa, InitItems.BLUE_RIBBON.get()), "Chiikawa kept a ribbon");
            })
            .thenSucceed();
    }

    /**
     * Both pets have just spoken when the cookie changes hands, Hachiware of its exam and Chiikawa at the shop: they say
     * the episode's lines all the same.
     */
    @GameTest(template = "floor16", batch = LINES_BATCH, timeoutTicks = EPISODE_TICKS)
    public static void the_cookie_lines_are_said_by_pets_that_have_just_spoken(GameTestHelper helper) {
        clearPetsAway(helper);
        AbstractPet hachiware = wild(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = chiikawaWithWages(helper, new BlockPos(9, STAND, 8));
        AtomicReference<PetSpeech.Said> passed = new AtomicReference<>();

        helper.startSequence()
            .thenWaitUntil(() -> {
                passWeeding(helper, hachiware);
                helper.assertTrue(engaged(hachiware), "nothing came of the exam");
            })
            .thenExecute(() -> {
                assertSaid(helper, hachiware, VoiceMoment.EXAM_PASS);
                passed.set(lastSaid(hachiware).orElseThrow());
            })
            .thenWaitUntil(() -> helper.assertTrue(carries(hachiware, InitItems.BLUE_RIBBON.get()),
                "Hachiware never got its ribbon"))
            .thenExecute(() -> {
                assertSaid(helper, chiikawa, VoiceMoment.TREAT);
                assertSaid(helper, hachiware, VoiceMoment.CONGRATULATED);
                long apart = lastSaid(hachiware).orElseThrow().gameTime() - passed.get().gameTime();
                helper.assertTrue(apart < PetVoices.of(hachiware.getType()).cooldownTicks(),
                    "the case proves nothing: " + apart + " ticks had gone by since Hachiware last spoke");
            })
            .thenSucceed();
    }

    /** With no Chiikawa about nobody else gives Hachiware a ribbon, money or not. */
    @GameTest(template = "floor16", batch = NO_GIVER_BATCH, timeoutTicks = NO_GIVER_TICKS)
    public static void with_no_chiikawa_about_a_pass_comes_to_nothing(GameTestHelper helper) {
        clearPetsAway(helper);
        AbstractPet hachiware = wild(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet usagi = wild(helper, InitEntity.USAGI_PET.get(), new BlockPos(9, STAND, 8));
        GameTestKit.putOff(usagi, ErrandIds.SHOP);
        usagi.pockets().stow(new ItemStack(Items.EMERALD, WAGES));
        helper.setBlock(new BlockPos(12, STAND, 4), InitBlocks.SHOP.get());

        helper.startSequence()
            .thenIdle(SENSED_TICKS)
            .thenExecute(() -> {
                passWeeding(helper, hachiware);
                helper.assertTrue(!engaged(hachiware) && !engaged(usagi), "somebody took up the episode");
            })
            .thenIdle(SENSED_TICKS)
            .thenExecute(() -> helper.assertTrue(Wallet.count(usagi.getBackpack()) == WAGES
                && !carries(hachiware, InitItems.BLUE_RIBBON.get()), "somebody who is not Chiikawa went shopping"))
            .thenSucceed();
    }

    /** Cut short between the hand-over and the first bite, the cookie goes back to Chiikawa and there is no ribbon. */
    @GameTest(template = "floor16", batch = CUT_BATCH, timeoutTicks = EPISODE_TICKS)
    public static void a_cookie_not_yet_eaten_goes_back_to_chiikawa(GameTestHelper helper) {
        clearPetsAway(helper);
        AbstractPet hachiware = wild(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(4, STAND, 8));
        AbstractPet chiikawa = chiikawaWithWages(helper, new BlockPos(9, STAND, 8));

        helper.startSequence()
            .thenWaitUntil(() -> {
                passWeeding(helper, hachiware);
                helper.assertTrue(engaged(hachiware), "nothing came of the exam");
            })
            .thenWaitUntil(() -> helper.assertTrue(count(chiikawa, InitItems.RIBBON_COOKIE.get()) == 1,
                "Chiikawa never bought the cookie"))
            .thenWaitUntil(() -> helper.assertTrue(count(chiikawa, InitItems.RIBBON_COOKIE.get()) == 0,
                "the cookie was never handed over"))
            .thenExecute(() -> PetMind.post(chiikawa, new Message.Moved("test")))
            .thenWaitUntil(() -> helper.assertTrue(!engaged(hachiware) && !engaged(chiikawa), "the episode went on"))
            .thenIdle(SENSED_TICKS)
            .thenExecute(() -> {
                helper.assertTrue(count(chiikawa, InitItems.RIBBON_COOKIE.get()) == 1,
                    "Chiikawa has " + count(chiikawa, InitItems.RIBBON_COOKIE.get()) + " cookies back");
                helper.assertFalse(carries(hachiware, InitItems.BLUE_RIBBON.get()), "a ribbon for a cookie never eaten");
            })
            .thenSucceed();
    }

    /** @return the Chiikawa, with money in its bag and a shop to spend it at across the yard */
    private static AbstractPet chiikawaWithWages(GameTestHelper helper, BlockPos at) {
        helper.setBlock(new BlockPos(12, STAND, 4), InitBlocks.SHOP.get());
        AbstractPet chiikawa = wild(helper, InitEntity.CHIIKAWA_PET.get(), at);
        // Or it would spend the money on itself first.
        GameTestKit.putOff(chiikawa, ErrandIds.SHOP);
        chiikawa.pockets().stow(new ItemStack(Items.EMERALD, WAGES));
        return chiikawa;
    }

    /** Has the pet hear that it has passed its weeding exam, as often as it takes for an episode's chance to come up. */
    private static void passWeeding(GameTestHelper helper, AbstractPet pet) {
        GlobalPos desk = GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(1, STAND, 1)));
        for (int roll = 0; roll < ROLLS && !engaged(pet); roll++) {
            pet.licences().set(QualificationData.WEEDING,
                new Licence(0, 0, 0, false, new ExamStage.Sat(desk, EXAM_DAY, true)));
            PetMind.post(pet, new Message.ResultsDue(QualificationData.WEEDING));
        }
    }

    /** Clears away the pets that are not this case's, which is the only one of its batch: those earlier ones left. */
    private static void clearPetsAway(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(AbstractPet.class, helper.getBounds().inflate(CLEARED))
            .forEach(AbstractPet::discard);
    }

    private static boolean engaged(AbstractPet pet) {
        return pet.getMind().errands().seat().isPresent();
    }
}
