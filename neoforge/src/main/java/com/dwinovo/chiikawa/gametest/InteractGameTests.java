package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.asTeam;
import static com.dwinovo.chiikawa.gametest.GameTestKit.player;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.wildPet;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.PetRules;
import com.dwinovo.chiikawa.menu.PetBackpackMenu;
import com.dwinovo.chiikawa.network.PetServerPacketHandler;
import com.dwinovo.chiikawa.shop.Wallet;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.payload.AdvancedOpenScreenPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

/**
 * What a right click does. Every instruction an owner can give a pet goes through one
 * hand and one button, so which of them happens depends on what is held and whether the
 * owner is crouching — a tangle worth pinning down.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InteractGameTests {
    private static final String BATCH = "chiikawa_interact";
    private static final int STAND = 2;
    /** Hurt this far below full, so a feed's healing is plain to see and cannot overshoot. */
    private static final float WOUND = 6.0F;

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /** Crouch and click, and the pet takes its next instruction: heel, sit, off you go. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void crouching_and_clicking_walks_through_the_instructions(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setPetDirective(PetDirective.FOLLOW);
        owner.setShiftKeyDown(true);
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        PetDirective first = pet.getPetDirective();
        pet.mobInteract(owner, InteractionHand.MAIN_HAND);
        PetDirective second = pet.getPetDirective();
        helper.assertFalse(second == first, Component.literal("crouching and clicking left the pet on the same instruction"));

        pet.mobInteract(owner, InteractionHand.MAIN_HAND);
        pet.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(pet.getPetDirective() == first,
            Component.literal("the instructions do not come back round to where they started"));
        helper.succeed();
    }

    /**
     * The pet screen's orders page: picking an order is the same as crouching and clicking
     * through to it, and it goes straight to the one picked.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void an_owner_can_order_a_pet_from_its_screen(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        owner.setPos(helper.absoluteVec(new BlockPos(3, STAND, 5).getCenter()));

        helper.assertTrue(PetServerPacketHandler.order(owner, pet, PetDirective.STAY), Component.literal("the owner's order was refused"));
        helper.assertTrue(pet.getPetDirective() == PetDirective.STAY, Component.literal("the pet did not take its owner's order"));
        helper.succeed();
    }

    /** Anybody's client can send anything; only the owner's orders are heard. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_stranger_cannot_order_somebody_elses_pet(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer stranger = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setPetDirective(PetDirective.FOLLOW);
        stranger.setPos(helper.absoluteVec(new BlockPos(3, STAND, 5).getCenter()));

        helper.assertFalse(PetServerPacketHandler.order(stranger, pet, PetDirective.FREE),
            Component.literal("a stranger's order was heard"));
        helper.assertTrue(pet.getPetDirective() == PetDirective.FOLLOW, Component.literal("the pet did what a stranger told it"));
        helper.succeed();
    }

    /** And an owner has to be near enough to be heard, as with any other screen. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void an_order_from_across_the_field_is_not_heard(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setPetDirective(PetDirective.FOLLOW);
        owner.setPos(helper.absoluteVec(new BlockPos(3, STAND, 3).getCenter()).add(40.0, 0.0, 0.0));

        helper.assertFalse(PetServerPacketHandler.order(owner, pet, PetDirective.STAY), Component.literal("an order carried forty blocks"));
        helper.assertTrue(pet.getPetDirective() == PetDirective.FOLLOW, Component.literal("the pet heard its owner from forty blocks off"));
        helper.succeed();
    }

    /** Food in hand for a pet that is already yours feeds it rather than taming it again. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void feeding_your_own_pet_heals_it(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setHealth(pet.getMaxHealth() - WOUND);
        float hurt = pet.getHealth();

        owner.setShiftKeyDown(false);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKIE));
        pet.mobInteract(owner, InteractionHand.MAIN_HAND);

        helper.assertTrue(pet.getHealth() > hurt, Component.literal("a fed pet was none the better for it"));
        helper.succeed();
    }

    /** Empty hand, standing up: the pet's backpack opens. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void clicking_a_pet_opens_its_backpack(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        owner.setShiftKeyDown(false);
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        // The stand-in has no game on the other end, so it is made one that declares it takes the opening.
        ChannelAttributes.getOrCreateAdHocChannels(owner.connection.getConnection()).add(AdvancedOpenScreenPayload.TYPE.id());

        pet.mobInteract(owner, InteractionHand.MAIN_HAND);

        helper.assertTrue(owner.containerMenu instanceof PetBackpackMenu menu && menu.getPet() == pet,
            Component.literal("clicking the pet did not open its backpack"));
        helper.succeed();
    }

    /** Somebody else's pet keeps its business to itself. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_stranger_cannot_open_a_pet_s_backpack(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer stranger = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        stranger.setShiftKeyDown(false);
        stranger.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        pet.mobInteract(stranger, InteractionHand.MAIN_HAND);

        helper.assertFalse(stranger.containerMenu instanceof PetBackpackMenu,
            Component.literal("a stranger got into somebody else's pet's backpack"));
        helper.succeed();
    }

    /** A player in the owner's team is the owner's friend, and may tell the pet to sit as the owner does, crouching. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_teammate_can_tell_a_pet_to_sit(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer friend = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setPetDirective(PetDirective.FOLLOW);
        friend.setShiftKeyDown(true);
        friend.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        asTeam(helper, () -> {
            pet.mobInteract(friend, InteractionHand.MAIN_HAND);

            helper.assertTrue(pet.getPetDirective() == PetDirective.STAY, Component.literal("a teammate's crouching click did not sit the pet down"));
            helper.succeed();
        }, owner, friend);
    }

    /** Somebody in no team with the owner is nobody's friend: crouching and clicking changes nothing. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_stranger_cannot_tell_a_pet_to_sit(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer stranger = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setPetDirective(PetDirective.FOLLOW);
        stranger.setShiftKeyDown(true);
        stranger.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        pet.mobInteract(stranger, InteractionHand.MAIN_HAND);

        helper.assertTrue(pet.getPetDirective() == PetDirective.FOLLOW, Component.literal("a stranger's crouching click changed the pet's orders"));
        helper.succeed();
    }

    /** The pet's bag has the owner's money and things in it: a friend does not get into it. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_teammate_cannot_open_the_backpack(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer friend = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        friend.setShiftKeyDown(false);
        friend.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        asTeam(helper, () -> {
            pet.mobInteract(friend, InteractionHand.MAIN_HAND);

            helper.assertFalse(friend.containerMenu instanceof PetBackpackMenu, Component.literal("a teammate got into the pet's backpack"));
            helper.succeed();
        }, owner, friend);
    }

    /** A friend may look after the pet: a snack heals it, and money goes into its bag. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_teammate_can_feed_and_pay(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer friend = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        pet.setHealth(pet.getMaxHealth() - WOUND);
        float hurt = pet.getHealth();
        friend.setShiftKeyDown(false);

        asTeam(helper, () -> {
            friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKIE));
            pet.mobInteract(friend, InteractionHand.MAIN_HAND);
            helper.assertTrue(pet.getHealth() > hurt, Component.literal("a snack from a teammate was none the better for it"));

            int money = Wallet.count(pet.getBackpack());
            friend.setItemInHand(InteractionHand.MAIN_HAND, Wallet.coins(2));
            pet.mobInteract(friend, InteractionHand.MAIN_HAND);
            helper.assertTrue(Wallet.count(pet.getBackpack()) == money + 2, Component.literal("a teammate's money did not go into the pet's bag"));
            helper.succeed();
        }, owner, friend);
    }

    /**
     * Money handed to a pet with nothing in its hand and no bag goes into its own pockets: its hand stays empty, so its job
     * does not change, the slot for its bag is left for a bag, and the bag's ten are not there to be filled.
     */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void money_goes_into_the_pockets_and_not_the_hand_or_the_bag(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        owner.setShiftKeyDown(false);
        int coins = Items.EMERALD.getDefaultMaxStackSize() / 2;
        owner.setItemInHand(InteractionHand.MAIN_HAND, Wallet.coins(coins));

        pet.mobInteract(owner, InteractionHand.MAIN_HAND);

        helper.assertTrue(Wallet.count(pet.getBackpack()) == coins, Component.literal("the pet has " + Wallet.count(pet.getBackpack()) + " emeralds"));
        helper.assertTrue(pet.getMainHandItem().isEmpty(), Component.literal("the money went into the pet's hand"));
        helper.assertTrue(pet.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), Component.literal("the money went into the pet's bag slot"));
        for (int slot = AbstractPet.BACKPACK_SIZE; slot < pet.getBackpack().getContainerSize(); slot++) {
            helper.assertTrue(pet.getBackpack().getItem(slot).isEmpty(), Component.literal("the money went into a bag the pet is not wearing"));
        }
        helper.succeed();
    }

    /** What the pet may do is for its owner to say: a stranger's rules are not heard, and a friend's are not either. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_stranger_cannot_change_the_rules(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer stranger = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        stranger.setPos(helper.absoluteVec(new BlockPos(3, STAND, 5).getCenter()));
        PetRules rules = PetRules.DEFAULT.withPickUp(false);

        helper.assertFalse(PetServerPacketHandler.rule(stranger, pet, rules), Component.literal("a stranger's rules were heard"));
        helper.assertTrue(pet.getRules().equals(PetRules.DEFAULT), Component.literal("the pet took rules from a stranger"));
        helper.succeed();
    }

    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void a_teammate_cannot_change_the_rules(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer friend = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        friend.setPos(helper.absoluteVec(new BlockPos(3, STAND, 5).getCenter()));

        asTeam(helper, () -> {
            helper.assertFalse(PetServerPacketHandler.rule(friend, pet, PetRules.DEFAULT.withPickUp(false)), Component.literal("a teammate's rules were heard"));
            helper.assertTrue(pet.getRules().equals(PetRules.DEFAULT), Component.literal("the pet took rules from a teammate"));
            helper.succeed();
        }, owner, friend);
    }

    /** The owner's rules from the screen are heard, from near enough, and the pet keeps them with its save. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = 100)
    public static void an_owner_can_change_the_rules_from_the_screen(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        AbstractPet pet = wildPet(helper, new BlockPos(3, STAND, 3));
        pet.tame(owner);
        owner.setPos(helper.absoluteVec(new BlockPos(3, STAND, 5).getCenter()));
        PetRules rules = PetRules.DEFAULT.withPickUp(false);

        helper.assertTrue(PetServerPacketHandler.rule(owner, pet, rules), Component.literal("the owner's rules were refused"));
        helper.assertTrue(pet.getRules().equals(rules), Component.literal("the pet did not take its owner's rules"));
        helper.succeed();
    }
}
