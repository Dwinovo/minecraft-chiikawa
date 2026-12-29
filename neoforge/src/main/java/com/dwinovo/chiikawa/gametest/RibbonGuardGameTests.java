package com.dwinovo.chiikawa.gametest;

import static com.dwinovo.chiikawa.gametest.GameTestKit.NOON;
import static com.dwinovo.chiikawa.gametest.GameTestKit.carries;
import static com.dwinovo.chiikawa.gametest.GameTestKit.count;
import static com.dwinovo.chiikawa.gametest.GameTestKit.holding;
import static com.dwinovo.chiikawa.gametest.GameTestKit.player;
import static com.dwinovo.chiikawa.gametest.GameTestKit.settleWorld;
import static com.dwinovo.chiikawa.gametest.GameTestKit.wildPet;
import static com.dwinovo.chiikawa.gametest.GameTestKit.worker;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.init.InitItems;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The blue ribbon that saves a pet's life once, and how a pet comes by it and keeps it: what a food leaves a pet that
 * eats it, death put off, and nowhere the ribbon goes of the pet's own accord.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RibbonGuardGameTests {
    private static final String BATCH = "chiikawa_ribbon_guard";
    private static final int STAND = 2;
    private static final BlockPos HERE = new BlockPos(3, STAND, 3);
    private static final int TICKS = 100;
    private static final int WORK_TICKS = 3600;

    private RibbonGuardGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void settle(ServerLevel level) {
        settleWorld(level, Difficulty.NORMAL, NOON);
    }

    /** A blow that would kill leaves a pet with a ribbon alive, as a totem leaves a player, and the ribbon spent. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = TICKS)
    public static void a_blue_ribbon_saves_a_pet_from_death(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, HERE);
        pet.pockets().stow(new ItemStack(InitItems.BLUE_RIBBON.get()));

        strike(pet, pet.damageSources().generic());

        helper.assertTrue(pet.isAlive() && !pet.isDeadOrDying(), Component.literal("the pet died with a blue ribbon in its bag"));
        helper.assertTrue(pet.getHealth() == 1.0F, Component.literal("the pet was left with " + pet.getHealth() + " health"));
        helper.assertTrue(pet.hasEffect(MobEffects.REGENERATION) && pet.hasEffect(MobEffects.ABSORPTION)
            && pet.hasEffect(MobEffects.FIRE_RESISTANCE), Component.literal("the pet was not given what a totem gives"));
        helper.assertTrue(!carries(pet, InitItems.BLUE_RIBBON.get()), Component.literal("the ribbon was not used up"));
        helper.assertTrue(count(pet, InitItems.SPENT_BLUE_RIBBON.get()) == 1, Component.literal("the pet has no spent ribbon to remember it by"));
        helper.succeed();
    }

    /** A ribbon that has saved a pet once saves it no more: the pet dies, and leaves its doll as ever. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = TICKS)
    public static void a_pet_with_only_a_spent_ribbon_dies(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, HERE);
        pet.pockets().stow(new ItemStack(InitItems.SPENT_BLUE_RIBBON.get()));

        strike(pet, pet.damageSources().generic());

        helper.assertTrue(pet.isDeadOrDying(), Component.literal("a spent ribbon saved the pet again"));
        helper.assertItemEntityPresent(InitItems.USAGI_DOLL.get(), HERE, 6.0);
        helper.succeed();
    }

    /** Every ribbon saves it once: two ribbons, two lives, and the third blow kills. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = TICKS)
    public static void two_ribbons_save_a_pet_twice(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, HERE);
        pet.pockets().stow(new ItemStack(InitItems.BLUE_RIBBON.get()));
        pet.pockets().stow(new ItemStack(InitItems.BLUE_RIBBON.get()));

        strike(pet, pet.damageSources().generic());
        helper.assertTrue(!pet.isDeadOrDying(), Component.literal("the first ribbon did not save it"));
        strike(pet, pet.damageSources().generic());
        helper.assertTrue(!pet.isDeadOrDying(), Component.literal("the second ribbon did not save it"));
        helper.assertTrue(count(pet, InitItems.SPENT_BLUE_RIBBON.get()) == 2,
            Component.literal("the pet has " + count(pet, InitItems.SPENT_BLUE_RIBBON.get()) + " spent ribbons"));
        strike(pet, pet.damageSources().generic());

        helper.assertTrue(pet.isDeadOrDying(), Component.literal("a third blow did not kill a pet that had two ribbons"));
        helper.succeed();
    }

    /** What a totem cannot stop, a ribbon does not: the pet dies with its ribbon unused. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = TICKS)
    public static void a_ribbon_does_not_stop_what_gets_past_invulnerability(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, HERE);
        pet.pockets().stow(new ItemStack(InitItems.BLUE_RIBBON.get()));

        strike(pet, pet.damageSources().genericKill());

        helper.assertTrue(pet.isDeadOrDying(), Component.literal("the ribbon stopped /kill"));
        helper.assertTrue(carries(pet, InitItems.BLUE_RIBBON.get()), Component.literal("the ribbon was used up for nothing"));
        helper.succeed();
    }

    /** The owner feeds its pet a ribbon cookie, and the pet keeps the ribbon the bag was tied with. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = TICKS)
    public static void a_pet_fed_a_ribbon_cookie_keeps_the_ribbon(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, HERE);

        feed(helper, pet, InitItems.RIBBON_COOKIE.get());

        helper.assertTrue(count(pet, InitItems.BLUE_RIBBON.get()) == 1, Component.literal("the pet has no blue ribbon"));
        helper.assertTrue(!carries(pet, InitItems.RIBBON_COOKIE.get()), Component.literal("the cookie was not eaten"));
        helper.succeed();
    }

    /** Any food that leaves something leaves it with a pet: in its bag, or at its feet when there is no room. */
    @GameTest(template = "floor8", batch = BATCH, timeoutTicks = TICKS)
    public static void what_a_food_leaves_goes_into_the_bag_or_to_the_feet(GameTestHelper helper) {
        AbstractPet pet = wildPet(helper, HERE);

        feed(helper, pet, Items.MUSHROOM_STEW);
        feed(helper, pet, Items.HONEY_BOTTLE);
        helper.assertTrue(carries(pet, Items.BOWL), Component.literal("the stew left the pet no bowl"));
        helper.assertTrue(carries(pet, Items.GLASS_BOTTLE), Component.literal("the honey left the pet no bottle"));

        while (pet.pockets().stow(new ItemStack(Items.STICK, 64)).isEmpty()) {
            // Until every pocket is taken.
        }
        feed(helper, pet, InitItems.RIBBON_COOKIE.get());

        helper.assertTrue(helper.getLevel()
            .getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(HERE)).inflate(3.0))
            .stream().anyMatch(dropped -> dropped.getItem().is(InitItems.BLUE_RIBBON.get())),
            Component.literal("with no room for it the ribbon is nowhere"));
        helper.succeed();
    }

    /** A farmer puts its crop away and keeps the ribbon that may save its life. */
    @GameTest(template = "floor16", batch = BATCH, timeoutTicks = WORK_TICKS)
    public static void a_pet_never_puts_its_blue_ribbon_in_a_chest(GameTestHelper helper) {
        AbstractPet pet = holding(worker(helper, new BlockPos(4, STAND, 4)), Items.WOODEN_HOE);
        pet.pockets().stow(new ItemStack(InitItems.BLUE_RIBBON.get()));
        pet.pockets().stow(new ItemStack(Items.WHEAT, 12));
        BlockPos chest = new BlockPos(7, STAND, 4);
        helper.setBlock(chest, Blocks.CHEST);

        helper.succeedWhen(() -> {
            helper.assertTrue(!carries(pet, Items.WHEAT), Component.literal("the pet has not put its wheat away"));
            helper.assertTrue(carries(pet, InitItems.BLUE_RIBBON.get())
                && helper.getBlockEntity(chest, ChestBlockEntity.class).countItem(InitItems.BLUE_RIBBON.get()) == 0,
                Component.literal("the pet put its blue ribbon in the chest"));
        });
    }

    /** A blow far harder than the pet can take, past the moment of grace the last one left it. */
    private static void strike(AbstractPet pet, DamageSource source) {
        pet.invulnerableTime = 0;
        pet.hurt(source, pet.getMaxHealth() * 10.0F);
    }

    /** The pet's owner gives it one of these to eat. */
    private static void feed(GameTestHelper helper, AbstractPet pet, Item food) {
        if (!pet.isTame()) {
            pet.tame(player(helper));
        }
        ServerPlayer owner = (ServerPlayer) pet.getOwner();
        owner.setShiftKeyDown(false);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food));
        pet.mobInteract(owner, InteractionHand.MAIN_HAND);
    }
}
