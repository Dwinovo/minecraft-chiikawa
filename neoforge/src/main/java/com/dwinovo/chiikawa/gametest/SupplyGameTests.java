package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.player;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.wildPet;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.LanguageData;
import com.dwinovo.chiikawa.data.ManualData;
import com.dwinovo.chiikawa.data.ModAdvancementProvider;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetInventory;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitTabs;
import com.dwinovo.chiikawa.item.BagItem;
import com.dwinovo.chiikawa.manual.ManualPage;
import com.dwinovo.chiikawa.menu.PetBackpackMenu;
import com.dwinovo.chiikawa.voice.PetVoices;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * The things a pet can be given: what it carries, what happens when that is taken away
 * again, and the one thing it eats rather than carries.
 */
@GameTestHolder(Constants.MOD_ID)
public final class SupplyGameTests {
    private static final String BATCH = "chiikawa_supply";
    private static final int STAND = 2;
    /** Where the bag's own slots start; the pockets before it are the pet's own. */
    private static final int FIRST_BAG_SLOT = AbstractPet.BACKPACK_SIZE;
    /** A spell of eagerness long enough that no case can tick through it by accident. */
    private static final int DISH = 6000;
    /** And one short enough that a case can wait it out. */
    private static final int SHORT_DISH = 5;

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /**
     * Everything the mod adds can be found in its creative tab. The tab is a list kept by
     * hand, and a new item left off it is an item nobody in creative can get.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void every_item_is_in_the_creative_tab(GameTestHelper helper) {
        Set<Item> listed = new HashSet<>();
        InitTabs.addMainItems(item -> listed.add(item.asItem()));
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(Constants.MOD_ID)) {
                helper.assertTrue(listed.contains(item), Component.literal(id + " is not in the creative tab"));
            }
        }
        helper.succeed();
    }

    /**
     * The handbook has the six chapters, in this order, each with its page on the website. A
     * chapter that is not listed is a chapter nobody can reach from the index.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void the_handbook_has_its_six_chapters_in_order(GameTestHelper helper) {
        List<Map.Entry<ResourceLocation, ManualPage>> chapters = ManualData.all().entrySet().stream()
            .sorted(Comparator.comparingInt(entry -> entry.getValue().order())).toList();
        helper.assertTrue(chapters.stream().map(entry -> entry.getKey().getPath()).toList()
            .equals(List.of("meet", "work", "shop", "care", "camera", Component.literal("licence"))),
            Component.literal("the chapters are " + chapters.stream().map(entry -> entry.getKey().getPath()).toList()));
        helper.assertTrue(chapters.stream().map(entry -> entry.getValue().link()).toList().equals(List.of(
            "play/taming", "play/work", "play/shop", "play/care", "play/camera", Component.literal("play/licence"))),
            Component.literal("the links are " + chapters.stream().map(entry -> entry.getValue().link()).toList()));
        helper.succeed();
    }

    /**
     * Every word the handbook's own chapters show is written in every language: a title, a
     * text or a bubble left out shows its raw key on the page, and so does the link line.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void every_handbook_word_is_written_in_every_language(GameTestHelper helper) {
        for (String locale : LanguageData.LOCALES) {
            Set<String> written = new HashSet<>();
            LanguageData.addTranslations(locale, (key, value) -> written.add(key));
            helper.assertTrue(written.contains("manual.chiikawa.more"), Component.literal(locale + " has no link line"));
            ManualData.all().forEach((id, page) -> {
                helper.assertTrue(written.contains(page.title()), Component.literal(locale + " has no " + page.title()));
                helper.assertTrue(written.contains(page.text()), Component.literal(locale + " has no " + page.text()));
                page.scene().actors().forEach(actor -> actor.motion().say().ifPresent(say ->
                    helper.assertTrue(written.contains(say), Component.literal(locale + " has no " + say))));
            });
        }
        helper.succeed();
    }

    /**
     * A pet in the handbook says only what it says in the world: one of its own lines, so
     * the handbook never puts a word in Usagi's mouth or a cry in Rakko's.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void every_pet_in_the_handbook_speaks_in_its_own_words(GameTestHelper helper) {
        ManualData.all().forEach((id, page) -> page.scene().actors().forEach(actor ->
            actor.pet().ifPresent(pet -> actor.motion().say().ifPresent(say -> {
                Set<String> own = new HashSet<>();
                PetVoices.of(BuiltInRegistries.ENTITY_TYPE.getValue(pet)).lines().values()
                    .forEach(lines -> lines.forEach(line -> own.add(line.text())));
                helper.assertTrue(own.contains(say), Component.literal(pet + " says " + say + " on " + id + ", not a line of its own"));
            }))));
        helper.succeed();
    }

    /**
     * A newcomer is handed the handbook, by the hidden advancement that marks their
     * arrival. Awarded by hand here — a case's player does not tick its way in as a joining
     * one does — to see what the reward gives.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_newcomer_is_handed_the_handbook(GameTestHelper helper) {
        ServerPlayer newcomer = player(helper);
        AdvancementHolder arrival = helper.getLevel().getServer().getAdvancements().get(ModAdvancementProvider.HANDBOOK);
        helper.assertTrue(arrival != null, Component.literal("there is no advancement to hand the handbook out"));

        newcomer.getAdvancements().award(arrival, "arrived");

        helper.assertTrue(newcomer.getInventory().contains(new ItemStack(InitItems.HANDBOOK.get())),
            Component.literal("a newcomer arrived and was handed nothing"));
        helper.succeed();
    }

    /**
     * Any bag on it is ten more slots, and the pet knows it is wearing one: the rucksack
     * and each of the pouches alike. Which one is the owner's choice, not the pet's.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void every_bag_adds_room(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));

        helper.assertFalse(pet.isWearingBag(), Component.literal("a pet turned up already wearing a bag"));
        for (Item bag : bags()) {
            pet.setItemSlot(EquipmentSlot.CHEST, new ItemStack(bag));
            helper.assertTrue(pet.isWearingBag(), Component.literal("a " + bag + " went on and the pet did not notice"));
        }
        helper.assertTrue(pet.getBackpack().getContainerSize() == AbstractPet.FULL_BACKPACK_SIZE,
            Component.literal("the bag's slots are not there to be used"));
        helper.succeed();
    }

    /**
     * Swapping one bag for another in the menu — a bag on the cursor, clicked onto the one
     * the pet wears — keeps what was in the old one: the pet never stood without a bag, so
     * the ten slots never shut and nothing lands on the floor.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void swapping_bags_keeps_what_is_in_them(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setItemSlot(EquipmentSlot.CHEST, new ItemStack(InitItems.BACKPACK.get()));
        pet.getBackpack().setItem(FIRST_BAG_SLOT, new ItemStack(Items.CAKE));
        PetBackpackMenu menu = new PetBackpackMenu(1, owner.getInventory(), pet);

        menu.setCarried(new ItemStack(InitItems.STAR_POUCH.get()));
        menu.clicked(PetInventory.BAG_SLOT, 0, ClickType.PICKUP, owner);

        helper.assertTrue(pet.getItemBySlot(EquipmentSlot.CHEST).is(InitItems.STAR_POUCH.get()),
            Component.literal("the star pouch did not go on"));
        helper.assertTrue(menu.getCarried().is(InitItems.BACKPACK.get()), Component.literal("the rucksack did not come off onto the cursor"));
        helper.assertTrue(pet.getBackpack().getItem(FIRST_BAG_SLOT).is(Items.CAKE), Component.literal("the cake did not stay with the pet"));
        helper.succeed();
    }

    /** The bag slot takes a bag, any bag, and nothing that is not one. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void the_bag_slot_takes_bags_and_nothing_else(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        Slot bagSlot = new PetBackpackMenu(1, owner.getInventory(), pet).slots.get(PetInventory.BAG_SLOT);

        for (Item bag : bags()) {
            helper.assertTrue(bagSlot.mayPlace(new ItemStack(bag)), Component.literal("the bag slot refused a " + bag));
        }
        helper.assertFalse(bagSlot.mayPlace(new ItemStack(Items.CAKE)), Component.literal("the bag slot took a cake"));
        helper.succeed();
    }

    /**
     * Take the bag off and what was in it lands on the floor. Anything else — vanishing,
     * or being stuffed into pockets that may already be full — loses a player's things.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void taking_the_bag_off_empties_it_onto_the_floor(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.setItemSlot(EquipmentSlot.CHEST, new ItemStack(InitItems.BACKPACK.get()));
        pet.getBackpack().setItem(FIRST_BAG_SLOT, new ItemStack(Items.CAKE));

        ItemStack removed = pet.carriedItems().removeItem(PetInventory.BAG_SLOT, 1);
        helper.assertTrue(removed.is(InitItems.BACKPACK.get()) && !pet.isWearingBag(),
            Component.literal("the item handler failed to take the bag off"));

        helper.assertTrue(pet.getBackpack().getItem(FIRST_BAG_SLOT).isEmpty(),
            Component.literal("the cake stayed in a bag nobody is wearing"));
        helper.assertItemEntityPresent(Items.CAKE, new BlockPos(3, STAND, 3), 4.0);
        helper.succeed();
    }

    /** Equipping through the menu changes the mob's equipment and leaves storage alone. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void the_worn_bag_is_part_of_what_the_pet_carries(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        ServerPlayer owner = player(helper);
        PetBackpackMenu menu = new PetBackpackMenu(1, owner.getInventory(), pet);
        menu.slots.get(PetInventory.BAG_SLOT).set(new ItemStack(InitItems.BACKPACK.get()));
        menu.slots.get(PetInventory.MAINHAND_SLOT).set(new ItemStack(Items.WOODEN_HOE));
        helper.assertTrue(pet.getMainHandItem().is(Items.WOODEN_HOE), Component.literal("the menu did not equip the hoe"));
        helper.assertTrue(pet.getBackpack().isEmpty(), Component.literal("equipment was also kept in storage"));
        pet.pockets().stow(new ItemStack(Items.WHEAT));
        helper.assertTrue(pet.getBackpack().getItem(0).is(Items.WHEAT) && pet.getMainHandItem().is(Items.WOODEN_HOE),
            Component.literal("the first pocket and the hand overlap"));

        helper.assertTrue(pet.getItemBySlot(EquipmentSlot.CHEST).is(InitItems.BACKPACK.get()),
            Component.literal("a bag put in the bag slot is not what the pet is wearing"));
        helper.succeed();
    }
    /**
     * The menu the client builds, which has no pet in it, must lay out exactly as many
     * slots as the one the server builds with the pet in hand. One short and the first
     * packet of contents runs off the end of the list, which the player does not see as a
     * missing slot — they see themselves thrown out of the world.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void both_sides_of_the_backpack_menu_lay_out_the_same_slots(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);

        int withPet = new PetBackpackMenu(1, owner.getInventory(), pet).slots.size();
        int withoutPet = new PetBackpackMenu(2, owner.getInventory(), PetBackpackMenu.NO_PET).slots.size();

        helper.assertTrue(withPet == withoutPet && withPet == 27 + 36,
            Component.literal("the server lays out " + withPet + " slots and the client " + withoutPet));
        helper.succeed();
    }

    /** A dish handed to your own pet is eaten, and the pet gets on with things quicker. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_dish_puts_a_pet_in_the_mood(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        // A mock player turns up in creative, where nothing in a hand is ever spent.
        owner.setGameMode(GameType.SURVIVAL);
        double plodding = pet.getAttributeValue(Attributes.MOVEMENT_SPEED);

        owner.setShiftKeyDown(false);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(InitItems.SIMPLE_DISH.get(), 2));
        pet.mobInteract(owner, InteractionHand.MAIN_HAND);

        helper.assertTrue(pet.isEager(), Component.literal("a pet ate a whole dish and thought nothing of it"));
        helper.assertTrue(pet.getAttributeValue(Attributes.MOVEMENT_SPEED) > plodding,
            Component.literal("an eager pet is no quicker about anything"));
        helper.assertTrue(owner.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
            Component.literal("the dish was not eaten"));
        helper.succeed();
    }

    /**
     * Two dishes at once would be a way to keep a pet permanently sprinting. A second one
     * tops the mood up instead, and the pet stays exactly as quick as one dish makes it.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void two_dishes_do_not_make_a_pet_twice_as_quick(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));

        pet.feedDish(DISH);
        double onDish = pet.getAttributeValue(Attributes.MOVEMENT_SPEED);
        pet.feedDish(DISH);

        helper.assertTrue(pet.getAttributeValue(Attributes.MOVEMENT_SPEED) == onDish,
            Component.literal("a second dish stacked on top of the first"));
        helper.succeed();
    }

    /** The mood is a spell, not a gift: it runs out, and the speed goes back with it. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 200)
    public static void the_mood_wears_off_and_takes_the_hurry_with_it(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        double plodding = pet.getAttributeValue(Attributes.MOVEMENT_SPEED);
        pet.feedDish(SHORT_DISH);

        helper.succeedWhen(() -> {
            helper.assertFalse(pet.isEager(), Component.literal("the mood never wore off"));
            helper.assertTrue(pet.getAttributeValue(Attributes.MOVEMENT_SPEED) == plodding,
                Component.literal("the mood wore off and left the pet hurrying anyway"));
        });
    }

    /** A dish from somebody else is a dish somebody else is holding. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_stranger_cannot_feed_your_pet(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer stranger = player(helper);
        stranger.setGameMode(GameType.SURVIVAL);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);

        stranger.setShiftKeyDown(false);
        stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(InitItems.SIMPLE_DISH.get()));
        pet.mobInteract(stranger, InteractionHand.MAIN_HAND);

        helper.assertFalse(pet.isEager(), Component.literal("somebody else's dish put the pet in the mood"));
        helper.assertTrue(stranger.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
            Component.literal("the dish was eaten by a pet that is not theirs"));
        helper.succeed();
    }

    /**
     * The ten slots a bag brings are shut until the bag is on. They are drawn as a hint
     * rather than as empty wells, and a shut slot is what makes that true rather than
     * decorative.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void the_bags_slots_stay_shut_until_a_bag_is_worn(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        PetBackpackMenu menu = new PetBackpackMenu(1, owner.getInventory(), pet);

        int first = PetInventory.FIRST_POCKET + FIRST_BAG_SLOT;
        ItemStack cake = new ItemStack(Items.CAKE);
        helper.assertFalse(pet.carriedItems().canPlaceItem(PetInventory.BAG_SLOT, cake),
            Component.literal("the item handler would equip a cake as a bag"));
        helper.assertFalse(pet.carriedItems().canPlaceItem(first, cake) || menu.slots.get(first).mayPlace(cake),
            Component.literal("an item could enter a pocket without a bag"));
        helper.assertFalse(menu.slots.get(first).isActive(),
            Component.literal("a pet with no bag had the bag's slots open"));

        pet.setItemSlot(EquipmentSlot.CHEST, new ItemStack(InitItems.BACKPACK.get()));

        helper.assertTrue(pet.carriedItems().canPlaceItem(first, cake) && menu.slots.get(first).mayPlace(cake),
            Component.literal("the bag did not open for both the menu and the item handler"));
        helper.assertTrue(menu.slots.get(first).isActive(),
            Component.literal("the bag went on and its slots stayed shut"));
        helper.succeed();
    }

    /** Every exchange, including taking the last item off, changes equipment, the job and the menu together. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void menu_equipment_and_the_mob_agree_after_repeated_swaps(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        PetBackpackMenu menu = new PetBackpackMenu(1, owner.getInventory(), pet);
        for (Item item : List.of(Items.WOODEN_HOE, Items.IRON_SWORD, Items.DIAMOND_SWORD)) {
            menu.setCarried(new ItemStack(item));
            menu.clicked(PetInventory.MAINHAND_SLOT, 0, ClickType.PICKUP, owner);
            helper.assertTrue(pet.getMainHandItem().is(item) && pet.getPetJobId() == pet.jobFromMainhand().id(),
                Component.literal("changing tools did not update the hand and job together"));
        }
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(PetInventory.MAINHAND_SLOT, 0, ClickType.PICKUP, owner);
        helper.assertTrue(pet.getMainHandItem().isEmpty() && pet.getPetJobId() == pet.jobFromMainhand().id(),
            Component.literal("taking the tool back did not clear the job"));
        menu.setCarried(new ItemStack(InitItems.BACKPACK.get()));
        menu.clicked(PetInventory.BAG_SLOT, 0, ClickType.PICKUP, owner);
        pet.getBackpack().setItem(FIRST_BAG_SLOT, new ItemStack(Items.CAKE));
        menu.clicked(PetInventory.BAG_SLOT, 0, ClickType.PICKUP, owner);
        helper.assertTrue(!pet.isWearingBag() && pet.getBackpack().getItem(FIRST_BAG_SLOT).isEmpty(),
            Component.literal("the menu left items in a removed bag"));
        helper.assertItemEntityPresent(Items.CAKE, new BlockPos(3, STAND, 3), 4.0);
        helper.succeed();
    }

    /** Wait for vanilla to apply each modifier before making the next change. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void attack_damage_follows_each_change_of_weapon(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        PetBackpackMenu menu = new PetBackpackMenu(1, owner.getInventory(), pet);
        Slot hand = menu.slots.get(PetInventory.MAINHAND_SLOT);
        double base = pet.getAttributeValue(Attributes.ATTACK_DAMAGE);

        helper.startSequence()
            .thenExecute(() -> hand.set(new ItemStack(Items.WOODEN_SWORD)))
            .thenWaitUntil(() -> helper.assertTrue(pet.getAttributeValue(Attributes.ATTACK_DAMAGE) == base + 3,
                Component.literal("the first sword did not increase damage")))
            .thenExecute(() -> hand.set(new ItemStack(Items.DIAMOND_SWORD)))
            .thenWaitUntil(() -> helper.assertTrue(pet.getAttributeValue(Attributes.ATTACK_DAMAGE) == base + 6,
                Component.literal("damage did not follow the change of weapon")))
            .thenExecute(() -> hand.set(ItemStack.EMPTY))
            .thenWaitUntil(() -> helper.assertTrue(pet.getAttributeValue(Attributes.ATTACK_DAMAGE) == base,
                Component.literal("the empty hand kept a weapon modifier")))
            .thenSucceed();
    }

    /** Every bag there is: the props that are bags. */
    private static List<Item> bags() {
        return InitItems.PROPS.stream().map(Supplier::get).filter(BagItem.class::isInstance)
            .map(Item.class::cast).toList();
    }
}
