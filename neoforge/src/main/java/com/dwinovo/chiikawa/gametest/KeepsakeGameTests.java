package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.carries;
import static com.dwinovo.chiikawa.gametest.GameTestKit.holding;
import static com.dwinovo.chiikawa.gametest.GameTestKit.owned;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.wild;
import static com.dwinovo.chiikawa.gametest.GameTestKit.worker;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.WorkData;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.PetRules;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandFile;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.entity.brain.errand.Plan;
import com.dwinovo.chiikawa.entity.brain.errand.work.Work;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkTarget;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.init.InitTag;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Keepsakes, of which the praise ribbon is the one there is: what a pet does about its own when it is gone, and that it
 * never parts with it. The numbers are the generated data pack's, the files a player gets.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KeepsakeGameTests {
    private static final String BATCH = "chiikawa_keepsake";
    private static final String DEPOSIT_BATCH = "chiikawa_keepsake_deposit";

    private static final int STAND = 2;
    private static final int LOOK_TICKS = 1200;
    /** Long enough for a pet's senses to have taken in the yard several times over. */
    private static final int SENSED_TICKS = 100;
    /** Long enough for a farmer with something to deliver to have walked to the chest and put it in. */
    private static final int DELIVERY_TICKS = 400;

    /** The errands as the data pack has them, put back after the case that has pets deliver keepsakes. */
    private static Map<ResourceLocation, ErrandFile> shipped = Map.of();

    private KeepsakeGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /** A pack that has pets deliver whatever is tagged as a keepsake: the pets still keep their own. */
    @BeforeBatch(batch = DEPOSIT_BATCH)
    public static void haveKeepsakesDelivered(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
        shipped = Errands.KIND.slot().all();
        ErrandFile deliver = shipped.get(WorkData.DELIVER);
        Map<ResourceLocation, ErrandFile> changed = new HashMap<>(shipped);
        changed.put(WorkData.DELIVER,
            new ErrandFile(deliver.work().map(KeepsakeGameTests::ofKeepsakes), deliver.settings()));
        Errands.KIND.slot().replace(changed);
    }

    @AfterBatch(batch = DEPOSIT_BATCH)
    public static void putTheDeliveriesBack(ServerLevel level) {
        Errands.KIND.slot().replace(shipped);
    }

    /**
     * A Hachiware whose ribbon is taken looks for it. Another Hachiware's ribbon on the floor is nothing to it; its own
     * it takes back, though its owner has told it to pick nothing up, and is done looking.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = LOOK_TICKS)
    public static void a_pet_looks_for_its_own_ribbon_and_takes_back_no_other(GameTestHelper helper) {
        AbstractPet pet = owned(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(4, STAND, 8));
        pet.setRules(new PetRules(false));
        ItemStack own = ribbonOf(pet);
        pet.stowOrDrop(own.copy());
        AbstractPet other = wild(helper, InitEntity.HACHIWARE_PET.get(), new BlockPos(13, STAND, 2));
        ItemStack others = ribbonOf(other);
        other.discard();
        ItemEntity[] theirs = new ItemEntity[1];

        helper.startSequence()
            .thenIdle(SENSED_TICKS)
            .thenExecute(() -> {
                helper.assertFalse(runs(pet, ErrandIds.LOOK_FOR_KEEPSAKE), "it looks for a ribbon it has");
                first(pet, own).setCount(0);
            })
            .thenWaitUntil(() -> helper.assertTrue(runs(pet, ErrandIds.LOOK_FOR_KEEPSAKE), "it never looked for its ribbon"))
            .thenExecute(() -> theirs[0] = lying(helper, others, new BlockPos(6, STAND, 8)))
            .thenIdle(SENSED_TICKS)
            .thenExecute(() -> {
                helper.assertTrue(theirs[0].isAlive() && !carries(pet, InitItems.PRAISE_RIBBON.get()),
                    "it took another Hachiware's ribbon");
                lying(helper, own, new BlockPos(9, STAND, 8));
            })
            .thenWaitUntil(() -> helper.assertTrue(carries(pet, InitItems.PRAISE_RIBBON.get()), "it left its ribbon lying"))
            .thenIdle(SENSED_TICKS)
            .thenExecute(() -> {
                helper.assertTrue(pet.keepsakes().isOwn(first(pet, own)), "the ribbon it took is not its own");
                helper.assertTrue(!runs(pet, ErrandIds.LOOK_FOR_KEEPSAKE)
                    && !pet.getBrain().hasMemoryValue(InitMemory.KEEPSAKE_ON_MIND.get()), "it is still looking");
                helper.assertTrue(theirs[0].isAlive(), "it took another Hachiware's ribbon as well");
            })
            .thenSucceed();
    }

    /** A pet brought back from its doll still knows its ribbon for its own, and looks for it when it is taken. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = LOOK_TICKS)
    public static void a_pet_brought_back_from_its_doll_still_looks_for_its_ribbon(GameTestHelper helper) {
        AbstractPet pet = owned(helper, InitEntity.USAGI_PET.get(), new BlockPos(3, STAND, 3));
        ItemStack own = ribbonOf(pet);
        pet.stowOrDrop(own.copy());
        pet.hurt(pet.damageSources().generic(), pet.getMaxHealth() * 2.0F);
        BlockPos cake = new BlockPos(5, STAND, 3);
        helper.setBlock(cake, Blocks.CAKE);
        AbstractPet[] back = new AbstractPet[1];

        helper.startSequence()
            .thenIdle(40)
            .thenExecute(() -> {
                Player player = GameTestKit.owner(helper);
                player.setItemInHand(InteractionHand.MAIN_HAND,
                    GameTestKit.dollNear(helper, new BlockPos(3, STAND, 3), InitItems.USAGI_DOLL.get()));
                helper.useBlock(cake, player);
            })
            .thenWaitUntil(() -> {
                back[0] = helper.getLevel()
                    .getEntitiesOfClass(AbstractPet.class, new AABB(helper.absolutePos(cake)).inflate(3.0))
                    .stream()
                    .filter(AbstractPet::isAlive)
                    .findFirst()
                    .orElse(null);
                helper.assertTrue(back[0] != null, "nothing came back from the cake");
            })
            .thenExecute(() -> {
                back[0].setPetDirective(PetDirective.FREE);
                helper.assertTrue(carries(back[0], InitItems.PRAISE_RIBBON.get()), "it came back without its ribbon");
                first(back[0], own).setCount(0);
            })
            .thenWaitUntil(() -> helper.assertTrue(runs(back[0], ErrandIds.LOOK_FOR_KEEPSAKE),
                "it came back not knowing the ribbon was its own"))
            .thenSucceed();
    }

    /** A farmer in a pack that has keepsakes delivered walks past the chest with its ribbon. */
    @GameTest(template = "floor16", batch = DEPOSIT_BATCH, timeoutTicks = LOOK_TICKS)
    public static void a_pet_never_deposits_its_keepsake(GameTestHelper helper) {
        BlockPos at = new BlockPos(8, STAND, 8);
        helper.setBlock(at, Blocks.CHEST);
        AbstractPet pet = holding(worker(helper, new BlockPos(4, STAND, 8)), Items.WOODEN_HOE);
        ItemStack own = ribbonOf(pet);
        pet.stowOrDrop(own.copy());

        helper.startSequence()
            .thenIdle(DELIVERY_TICKS)
            .thenExecute(() -> {
                Container chest = (ChestBlockEntity) helper.getBlockEntity(at);
                helper.assertTrue(chest.isEmpty() && carries(pet, InitItems.PRAISE_RIBBON.get()), "it put its ribbon away");
            })
            .thenSucceed();
    }

    /** @return a ribbon the pet has been given, which says it is that pet's */
    static ItemStack ribbonOf(AbstractPet pet) {
        ItemStack ribbon = new ItemStack(InitItems.PRAISE_RIBBON.get());
        pet.keepsakes().gain(pet, ribbon);
        return ribbon;
    }

    /** @return the stack on the floor there */
    static ItemEntity lying(GameTestHelper helper, ItemStack stack, BlockPos at) {
        ItemEntity item = helper.spawnItem(stack.getItem(), at);
        item.setItem(stack.copy());
        return item;
    }

    private static <P extends Plan, T> Work<P, T> delivering(Work<P, T> work) {
        return new Work<>(work.action(), work.category(), work.counter(), work.requires(),
            Optional.of(new WorkTarget.Container(InitTag.ENTITY_DELEVER_CONTAINER, InitTag.KEEPSAKE,
                "no_container")), work.pastime());
    }

    private static Work<?, ?> ofKeepsakes(Work<?, ?> work) {
        return delivering(work);
    }

    /** @return the first stack of the pet's that is the same item */
    private static ItemStack first(AbstractPet pet, ItemStack like) {
        for (int slot = 0; slot < pet.getBackpack().getContainerSize(); slot++) {
            ItemStack stack = pet.getBackpack().getItem(slot);
            if (stack.is(like.getItem())) {
                return stack;
            }
        }
        throw new AssertionError("the pet has no " + like.getItem());
    }

    private static boolean engaged(AbstractPet pet) {
        return pet.getMind().errands().seat().isPresent();
    }

    private static boolean runs(AbstractPet pet, ResourceLocation errand) {
        return pet.getIntent().filter(errand::equals).isPresent();
    }
}
