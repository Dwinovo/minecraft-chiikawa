package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.carries;
import static com.dwinovo.chiikawa.gametest.GameTestKit.holding;
import static com.dwinovo.chiikawa.gametest.GameTestKit.ownedPet;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.worker;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.gifting.GiftOccasion;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitMemory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.Level;

/**
 * What a pet keeps of its memories when its save holds one the build has no place for. Vanilla reads the saved
 * brain entry by entry but puts the entries together as one result, so the answer is not plain from the save: it
 * decides whether a memory may be retired by taking it out of the pet's list, or has to stay registered for the
 * saves that still hold it, and what an older build makes of the save of a newer one.
 */
@GameTestHolder(Constants.MOD_ID)
public final class SaveGameTests {
    private static final String BATCH = "chiikawa_save";
    private static final int STAND = 2;
    private static final int PHOTO_REST = 9000;
    private static final int GIFT_REST = 4000;
    private static final long SHOP_REST_UNTIL = 80_000L;
    private static final ResourceLocation PLAINS = ResourceLocation.withDefaultNamespace("plains");
    private static final GlobalPos HOME = GlobalPos.of(Level.OVERWORLD, new BlockPos(1, 64, 1));
    /** Registered by nobody: what a memory the build has retired, or never had, is to the build. */
    private static final String UNREGISTERED = "chiikawa:retired_memory";
    /** Registered by vanilla, and not in the list of memories a pet has. */
    private static final String UNLISTED = "minecraft:last_slept";
    /** The memories 0.1.3 saved for the blocks a farmer sees, which are registered and not in the list a pet has. */
    private static final List<String> RETIRED_FARM_BLOCKS = List.of("chiikawa:harvest_pos", "chiikawa:plant_pos",
        "chiikawa:container_pos", "chiikawa:weed_pos", "chiikawa:mushroom_pos");

    /**
     * One memory the mod saves, as a pet that has been about has it.
     *
     * @param name what to call it in a failure
     * @param remember gives it to the pet
     * @param remembers whether the pet has it as it was given
     */
    private record Memory(String name, Consumer<AbstractPet> remember, Predicate<AbstractPet> remembers) {
    }

    private static final List<Memory> MEMORIES = List.of(
        new Memory("home", pet -> pet.getBrain().setMemory(MemoryModuleType.HOME, HOME),
            pet -> pet.getBrain().getMemory(MemoryModuleType.HOME).equals(Optional.of(HOME))),
        new Memory("photo_cooldown",
            pet -> pet.getBrain().setMemoryWithExpiry(InitMemory.PHOTO_COOLDOWN.get(), Unit.INSTANCE, PHOTO_REST),
            pet -> pet.getBrain().hasMemoryValue(InitMemory.PHOTO_COOLDOWN.get())),
        new Memory("gift_cooldown",
            pet -> pet.getBrain().setMemoryWithExpiry(InitMemory.GIFT_COOLDOWN.get(), Unit.INSTANCE, GIFT_REST),
            pet -> pet.getBrain().hasMemoryValue(InitMemory.GIFT_COOLDOWN.get())),
        new Memory("errand_rests",
            pet -> pet.getBrain().setMemory(InitMemory.ERRAND_RESTS.get(), Map.of(ErrandIds.SHOP, SHOP_REST_UNTIL)),
            pet -> pet.getBrain().getMemory(InitMemory.ERRAND_RESTS.get()).equals(Optional.of(Map.of(ErrandIds.SHOP, SHOP_REST_UNTIL)))),
        new Memory("photographed_biomes", pet -> pet.getBrain().setMemory(InitMemory.PHOTOGRAPHED_BIOMES.get(), List.of(PLAINS)),
            pet -> pet.getBrain().getMemory(InitMemory.PHOTOGRAPHED_BIOMES.get()).equals(Optional.of(List.of(PLAINS)))));

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /** A save from before the hand and the worn bag moved to vanilla equipment, including the last extra pocket. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 20)
    public static void old_equipment_and_pockets_survive_migration_and_another_save(GameTestHelper helper) {
        AbstractPet pet = ownedPet(helper, new BlockPos(3, 2, 3));
        AbstractPet migrated = readBack(helper, pet, saved -> {
            saved.remove("Pockets");
            NonNullList<ItemStack> legacy = NonNullList.withSize(27, ItemStack.EMPTY);
            legacy.set(0, new ItemStack(Items.WOODEN_HOE));
            legacy.set(1, new ItemStack(InitItems.BACKPACK.get()));
            legacy.set(2, new ItemStack(Items.COOKIE, 7));
            legacy.set(26, new ItemStack(Items.DIAMOND, 3));
            saved.put("Backpack", ContainerHelper.saveAllItems(new CompoundTag(), legacy, helper.getLevel().registryAccess()));
        });
        AbstractPet loaded = readBack(helper, migrated, saved ->
            helper.assertFalse(saved.contains("Backpack"), Component.literal("the legacy equipment copy was saved again")));
        for (AbstractPet restored : List.of(migrated, loaded)) {
            helper.assertTrue(restored.getMainHandItem().is(Items.WOODEN_HOE) && restored.isWearingBag(),
                Component.literal("the old equipment did not reach the mob's equipment slots"));
            helper.assertTrue(restored.carriedItems().countItem(Items.WOODEN_HOE) == 1
                && restored.carriedItems().countItem(InitItems.BACKPACK.get()) == 1, Component.literal("equipment was duplicated"));
            helper.assertTrue(restored.getBackpack().getItem(0).getCount() == 7
                && restored.getBackpack().getItem(0).is(Items.COOKIE)
                && restored.getBackpack().getItem(24).getCount() == 3
                && restored.getBackpack().getItem(24).is(Items.DIAMOND), Component.literal("the contents shifted during migration"));
        }
        helper.succeed();
    }

    /** The control: with nothing in the save the pet has no place for, every memory comes back. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 20)
    public static void a_save_of_a_pet_with_memories_loads_with_all_of_them(GameTestHelper helper) {
        AbstractPet loaded = readBack(helper, remembering(helper), saved -> {
        });

        helper.assertTrue(forgotten(loaded).isEmpty(), Component.literal("the pet lost " + forgotten(loaded) + " in a save and a load"));
        helper.succeed();
    }

    /**
     * A memory id nobody registered in the save is not loaded, and the pet still loads. On this version it takes every
     * other memory of the pet down with it: the home, the cooldowns, the rests, the photographed biomes. So an id a save may
     * hold stays registered, and a build that does not know an id a newer build saved, as an older build does not know the
     * rests the errands keep, loses these.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 20)
    public static void a_save_holding_a_memory_nobody_registered_loads_without_it(GameTestHelper helper) {
        AbstractPet loaded = readBack(helper, remembering(helper), saved -> {
            CompoundTag retired = new CompoundTag();
            retired.putBoolean("value", true);
            memoriesOf(saved).put(UNREGISTERED, retired);
        });

        helper.assertTrue(forgotten(loaded).size() == MEMORIES.size(),
            Component.literal("the pet kept all but " + forgotten(loaded) + " of its memories; vanilla was found to drop every one"));
        helper.succeed();
    }

    /**
     * A memory that is registered but not in the pet's list is left out alone: the rest of the save loads. So a
     * memory is retired from a pet by taking it out of the list and keeping it registered.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 20)
    public static void a_save_holding_a_registered_memory_the_pet_has_no_place_for_loads_with_the_others(GameTestHelper helper) {
        AbstractPet loaded = readBack(helper, remembering(helper), saved -> {
            CompoundTag slept = new CompoundTag();
            slept.putLong("value", 5L);
            memoriesOf(saved).put(UNLISTED, slept);
        });

        helper.assertTrue(forgotten(loaded).isEmpty(), Component.literal("the pet lost " + forgotten(loaded) + " for a memory it has no place for"));
        helper.assertFalse(memoriesOf(save(loaded)).contains(UNLISTED), Component.literal("the memory it has no place for was saved again"));
        helper.succeed();
    }

    /**
     * The present a pet has in mind is saved with the pet, in its own NBT and not among the memories, so a save of 0.1.3
     * holds none and loads a pet with none, and a save of 0.1.4 holds it and loads it back, the other memories with it.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 20)
    public static void a_present_in_mind_is_saved_with_the_pet_and_a_save_without_one_loads_none(GameTestHelper helper) {
        AbstractPet pet = ownedPet(helper, new BlockPos(3, STAND, 3));
        // A finished roll of film is the occasion that is certain, and the pet has the roll to give.
        PetMind.post(pet, new Message.Occasion(GiftOccasion.FILM_FULL, Optional.of(new ItemStack(Items.PAPER))));
        helper.assertTrue(pet.giftIntentions().held().isPresent(), Component.literal("the pet did not think of a present"));
        CompoundTag saved = save(pet);
        helper.assertTrue(saved.contains("GiftIntention"), Component.literal("the present in mind was not saved"));
        helper.assertFalse(memoriesOf(saved).keySet().stream().anyMatch(key -> key.contains("gift_intention")),
            Component.literal("the present in mind was saved among the memories"));

        AbstractPet loaded = (AbstractPet) EntityType.create(saved, helper.getLevel(), EntitySpawnReason.LOAD).orElseThrow();
        helper.assertTrue(loaded.giftIntentions().held().map(held -> held.occasion() == GiftOccasion.FILM_FULL
            && held.readyAt() == pet.giftIntentions().held().orElseThrow().readyAt()
            && held.keepsake().filter(keepsake -> keepsake.is(Items.PAPER)).isPresent()).orElse(false),
            Component.literal("the present in mind was not as it was after a save and a load: " + loaded.giftIntentions().held()));

        saved.remove("GiftIntention");
        helper.assertTrue(((AbstractPet) EntityType.create(saved, helper.getLevel(), EntitySpawnReason.LOAD).orElseThrow()).giftIntentions().held().isEmpty(),
            Component.literal("a save from before presents were thought of loaded one"));
        helper.succeed();
    }

    /**
     * The farm blocks a pet of 0.1.3 and before saved were retired for the work sensor's, which are not saved. A farmer
     * loaded from such a save keeps every other memory and drops the old blocks alone, and finds its crop again at the
     * sensor's next scan and goes on harvesting.
     */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = 1200)
    public static void a_farmer_loaded_from_a_save_holding_the_retired_farm_blocks_keeps_the_rest_and_goes_on_harvesting(
            GameTestHelper helper) {
        AbstractPet farmer = holding(worker(helper, new BlockPos(4, STAND, 4)), Items.WOODEN_HOE);
        // Its home is where it works, unlike the home the other cases give a pet, which is not in this test's world.
        GlobalPos home = GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(4, STAND, 4)));
        MEMORIES.stream().filter(memory -> !memory.name().equals("home")).forEach(memory -> memory.remember().accept(farmer));
        farmer.getBrain().setMemory(MemoryModuleType.HOME, home);
        CompoundTag saved = save(farmer);
        for (String retired : RETIRED_FARM_BLOCKS) {
            CompoundTag block = new CompoundTag();
            block.put("value", new IntArrayTag(new int[] {5, 64, 6}));
            memoriesOf(saved).put(retired, block);
        }
        farmer.discard();
        AbstractPet loaded = (AbstractPet) EntityType.create(saved, helper.getLevel(), EntitySpawnReason.LOAD).orElseThrow();
        // The one it was saved from is only removed at the end of the tick, and a level takes no second creature of one id.
        loaded.setUUID(UUID.randomUUID());
        helper.assertTrue(helper.getLevel().addFreshEntity(loaded), Component.literal("the loaded farmer was not added to the level"));

        helper.assertTrue(lostBesidesHome(loaded, home).isEmpty(),
            Component.literal("the farmer lost " + lostBesidesHome(loaded, home) + " for the farm blocks it had saved"));
        for (String retired : RETIRED_FARM_BLOCKS) {
            helper.assertFalse(memoriesOf(save(loaded)).contains(retired), Component.literal(retired + " was saved again"));
        }
        BlockPos crop = new BlockPos(7, STAND, 4);
        helper.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));

        helper.succeedWhen(() -> {
            helper.assertTrue(carries(loaded, Items.WHEAT), Component.literal("the farmer had not reaped the crop"));
            helper.assertTrue(lostBesidesHome(loaded, home).isEmpty(), Component.literal("the farmer lost " + lostBesidesHome(loaded, home) + " on the way"));
        });
    }

    /** @return the names of the memories the farmer no longer has as it was given them, its home being the one it was given */
    private static List<String> lostBesidesHome(AbstractPet pet, GlobalPos home) {
        List<String> lost = new ArrayList<>(forgotten(pet).stream().filter(name -> !name.equals("home")).toList());
        if (!pet.getBrain().getMemory(MemoryModuleType.HOME).equals(Optional.of(home))) {
            lost.add("home");
        }
        return lost;
    }

    private static AbstractPet remembering(GameTestHelper helper) {
        AbstractPet pet = ownedPet(helper, new BlockPos(3, STAND, 3));
        MEMORIES.forEach(memory -> memory.remember().accept(pet));
        return pet;
    }

    /** @return the names of the memories the pet no longer has as it was given them */
    private static List<String> forgotten(AbstractPet pet) {
        return MEMORIES.stream().filter(memory -> !memory.remembers().test(pet)).map(Memory::name).toList();
    }

    /** The pet as the game reads it from a save of the pet, with the save changed first as another build might have. */
    private static AbstractPet readBack(GameTestHelper helper, AbstractPet pet, Consumer<CompoundTag> change) {
        CompoundTag saved = save(pet);
        change.accept(saved);
        return (AbstractPet) EntityType.create(saved, helper.getLevel(), EntitySpawnReason.LOAD).orElseThrow();
    }

    private static CompoundTag save(AbstractPet pet) {
        CompoundTag saved = new CompoundTag();
        pet.save(saved);
        return saved;
    }

    private static CompoundTag memoriesOf(CompoundTag saved) {
        return saved.getCompoundOrEmpty("Brain").getCompoundOrEmpty("memories");
    }
}
