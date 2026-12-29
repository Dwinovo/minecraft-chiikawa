package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.holding;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.worker;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.EpisodeData;
import com.dwinovo.chiikawa.data.WorkData;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.episode.EpisodeDefinition;
import com.dwinovo.chiikawa.episode.EpisodeDefinitions;
import com.dwinovo.chiikawa.episode.EpisodeSeat;
import com.dwinovo.chiikawa.episode.Episodes;
import com.dwinovo.chiikawa.init.InitEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a pet answers when it is asked to take a role in an episode, without the other pet playing its own: the episode is
 * set going as if the asking pet had taken up its role, and what the asked one makes of it is read from what it does and
 * the episode it has a place in.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InvitationGameTests {
    private static final String BATCH = "chiikawa_invitation";
    private static final int STAND = 2;
    /** Long enough for the pet to read what it is told, answer and decide what to do about it. */
    private static final int ANSWER_TICKS = 5;
    private static final int LONG_WAIT = 100;
    private static final int WORK_TICKS = 3600;

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /**
     * A pet on its way to sow a field is on an errand that matters as much as work does, which is more than a scene: it says
     * no, and goes on sowing, as a pet at work was never pulled off it for a visit.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = WORK_TICKS)
    public static void a_pet_at_work_is_not_called_away_to_play(GameTestHelper helper) {
        AbstractPet farmer = holding(worker(helper, new BlockPos(3, STAND, 4)), Items.WOODEN_HOE);
        farmer.pockets().stow(new ItemStack(Items.WHEAT_SEEDS, 8));
        // Within the farmer's sight, which is five blocks, from where it stands: farther off it only sets off for the field if
        // its stroll takes it within sight, and in 1 of 150 copies it had not in an hour.
        helper.setBlock(new BlockPos(7, STAND - 1, 4),
            Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));

        // Told to sit so it never sets off itself, to be the one asking.
        AbstractPet momonga = GameTestKit.owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(3, STAND, 8));
        momonga.setPetDirective(PetDirective.STAY);
        AtomicReference<UUID> asked = new AtomicReference<>();

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(farmer.getMind().errands().isOn(WorkData.PLANT), "the farmer never set off to sow"))
            .thenExecute(() -> asked.set(ask(helper, momonga, farmer)))
            .thenIdle(ANSWER_TICKS)
            .thenExecuteFor(ANSWER_TICKS, () -> {
                helper.assertTrue(farmer.getMind().errands().seat().isEmpty(), "the farmer said yes to a visit");
                helper.assertTrue(Episodes.of(helper.getLevel()).running(asked.get()).isEmpty(), "the asking pet was not told no");
                helper.assertFalse(farmer.getMind().errands().isOn(ErrandIds.COOPERATE), "the farmer stopped to play along");
                helper.assertTrue(farmer.getMind().errands().isOn(WorkData.PLANT), "the farmer was called away from its sowing");
            })
            .thenSucceed();
    }

    /** A pet that has said yes to one pet has nothing to say yes to another with: it waits for the first. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 4 * ANSWER_TICKS + LONG_WAIT)
    public static void a_pet_that_has_said_yes_is_not_asked_away_by_a_second(GameTestHelper helper) {
        AbstractPet chiikawa = GameTestKit.wild(helper, InitEntity.CHIIKAWA_PET.get(), new BlockPos(8, STAND, 8));
        // Both told to sit so they never set off themselves, to be the ones asking.
        AbstractPet momonga = GameTestKit.owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(4, STAND, 8));
        momonga.setPetDirective(PetDirective.STAY);
        AbstractPet another = GameTestKit.owned(helper, InitEntity.MOMONGA_PET.get(), new BlockPos(8, STAND, 11));
        another.setPetDirective(PetDirective.STAY);
        AtomicReference<UUID> first = new AtomicReference<>();
        AtomicReference<UUID> second = new AtomicReference<>();

        helper.startSequence()
            .thenIdle(ANSWER_TICKS)
            .thenExecute(() -> {
                first.set(ask(helper, momonga, chiikawa));
                second.set(ask(helper, another, chiikawa));
            })
            .thenIdle(ANSWER_TICKS)
            .thenExecuteFor(ANSWER_TICKS, () -> {
                helper.assertTrue(chiikawa.getMind().errands().seat().map(EpisodeSeat::episode).filter(first.get()::equals)
                    .isPresent(), "Chiikawa did not wait for the pet that asked first");
                helper.assertTrue(Episodes.of(helper.getLevel()).running(second.get()).isEmpty(),
                    "the second to ask was not told no");
                helper.assertTrue(chiikawa.getMind().errands().isOn(ErrandIds.COOPERATE), "Chiikawa did not stop to play along");
            })
            .thenSucceed();
    }

    /** @return the episode of Momonga clinging on to the pet, set going so that it is asked to be clung to */
    private static UUID ask(GameTestHelper helper, AbstractPet asker, AbstractPet pet) {
        EpisodeDefinition cling = EpisodeDefinitions.all().get(EpisodeData.CLING);
        Map<String, AbstractPet> cast = new LinkedHashMap<>();
        cast.put("clinger", asker);
        cast.put("clung_to", pet);
        return Episodes.of(helper.getLevel()).begin(EpisodeData.CLING, cling, cast, "clinger").id();
    }
}
