package com.dwinovo.chiikawa.entity.interact;

import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.PetFriends;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.entity.brain.personality.PetPersonalities;
import com.dwinovo.chiikawa.happening.Happening;
import com.dwinovo.chiikawa.happening.Happenings;
import com.dwinovo.chiikawa.platform.Services;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitTag;
import com.dwinovo.chiikawa.qualification.PetExams;
import com.dwinovo.chiikawa.shop.Wallet;
import com.dwinovo.chiikawa.voice.PetSpeech;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class PetInteractHandler {
    private static final float TAME_CHANCE = 0.3F;
    /**
     * What a snack is worth to a pet. Shared with the pet buying its own: a cookie heals
     * the same whether an owner hands it over or the pet queues up for it.
     */
    public static final float FEED_HEAL = 4.0F;
    /** How long a dish keeps a pet in the mood: a Minecraft day's work is 24000. */
    private static final int DISH_TICKS = 6000;

    private PetInteractHandler() {
    }

    public static InteractionResult handle(AbstractPet pet, Player player, InteractionHand hand) {
        Level level = pet.level();
        boolean isTame = pet.isTame();
        boolean isOwner = pet.isOwnedBy(player);
        // The owner's friends may tell it what to do and look after it, but what is the owner's is theirs alone.
        boolean mayCommand = PetFriends.mayCommand(pet, player);
        boolean isSneaking = player.isShiftKeyDown();
        ItemStack held = player.getItemInHand(hand);
        boolean isFood = held.is(InitTag.ENTITY_TAME_FOODS);

        if (!isTame && isFood) {
            return handleTame(level, pet, player, hand);
        }
        if (mayCommand && held.is(InitItems.SIMPLE_DISH.get())) {
            return handleDish(level, pet, player, hand);
        }
        if (isTame && isOwner && PetExams.bookOf(held).isPresent()) {
            return handleBook(level, pet, player, hand, PetExams.bookOf(held).get());
        }
        if (mayCommand && Wallet.isMoney(held)) {
            return handleGiveMoney(level, pet, player, hand);
        }
        if (mayCommand && isFood) {
            return handleFeed(level, pet, player, hand);
        }
        if (mayCommand && isSneaking) {
            return handleDirectiveChange(level, pet, player);
        }
        if (isTame && isOwner && !isSneaking && held.isEmpty() && !pet.getPendingGift().isEmpty()) {
            return handleClaimGift(level, pet, player);
        }
        if (mayCommand && !isSneaking && pet.getMind().asking()) {
            return handlePraise(level, pet, player);
        }
        if (isTame && isOwner && !isSneaking && !isFood) {
            return handleOpenMenu(level, pet, player);
        }

        return InteractionResult.PASS;
    }

    private static InteractionResult handleTame(Level level, AbstractPet pet, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            if (!player.isCreative()) {
                player.getItemInHand(hand).shrink(1);
            }
            if (level.getRandom().nextFloat() < TAME_CHANCE) {
                pet.tame(player);
                pet.playTameSound();
                pet.triggerReaction(PetReaction.HAPPY);
                PetSpeech.say(pet, VoiceMoment.TAME);
                level.broadcastEntityEvent(pet, (byte) 7);
            }
            else {
                pet.triggerReaction(PetReaction.CONFUSED);
                level.broadcastEntityEvent(pet, (byte) 6);
            }
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /**
     * A proper meal rather than a snack: it heals nothing and instead puts the pet in the
     * mood to work for a while. Fed to a pet that is already eager, it tops the mood up
     * rather than stacking — two dishes at once would be a way to keep a pet permanently
     * sprinting, which is not what a meal is.
     */
    private static InteractionResult handleDish(Level level, AbstractPet pet, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            if (!player.getAbilities().instabuild) {
                player.getItemInHand(hand).shrink(1);
            }
            pet.feedDish(DISH_TICKS);
            pet.triggerReaction(PetReaction.HAPPY);
            pet.playTameSound();
            PetMind.nudge(pet, "fed");
            Happenings.report((ServerLevel) level, new Happening.Treated(pet, Happening.Treat.MEAL));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /**
     * A licence's book, read for the next exam. A pet with no use for it - it has read one
     * already and not sat since, or holds every grade - does not take it, and the book is
     * not spent.
     */
    private static InteractionResult handleBook(Level level, AbstractPet pet, Player player, InteractionHand hand,
            ResourceLocation licence) {
        if (!level.isClientSide()) {
            if (!PetExams.read(pet, licence)) {
                pet.triggerReaction(PetReaction.CONFUSED);
                return InteractionResult.PASS;
            }
            if (!player.getAbilities().instabuild) {
                player.getItemInHand(hand).shrink(1);
            }
            pet.triggerReaction(PetReaction.HAPPY);
            pet.playTameSound();
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /**
     * Spending money is the pet's business; where it comes from need not be. An owner can
     * hand over money and let the pet go and choose something for itself, which is the
     * whole difference between a pet and a vending machine.
     */
    private static InteractionResult handleGiveMoney(Level level, AbstractPet pet, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            ItemStack held = player.getItemInHand(hand);
            // The pockets copy what they are given and hands back what did not fit, leaving the
            // stack in the hand as it was: what the pet took is taken from the hand here.
            ItemStack left = pet.pockets().stow(held);
            if (left.getCount() == held.getCount()) {
                // Nowhere to put it: nothing changes hands rather than the coins vanishing.
                return InteractionResult.PASS;
            }
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, left);
            }
            pet.triggerReaction(PetReaction.HAPPY);
            pet.playTameSound();
            PetMind.nudge(pet, "paid");
            Happenings.report((ServerLevel) level, new Happening.Treated(pet, Happening.Treat.MONEY));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** A snack heals the pet, and one it likes may put a present in its mind. */
    private static InteractionResult handleFeed(Level level, AbstractPet pet, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            Item food = player.getItemInHand(hand).getItem();
            if (!player.isCreative()) {
                player.getItemInHand(hand).shrink(1);
            }
            if (pet.getHealth() < pet.getMaxHealth()) {
                pet.heal(FEED_HEAL);
                pet.triggerReaction(PetReaction.HAPPY);
            }
            if (PetPersonalities.of(pet.getType()).likes().stream().anyMatch(liking -> liking.item() == food)) {
                Happenings.report((ServerLevel) level, new Happening.Treated(pet, Happening.Treat.SNACK));
            }
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** The one who crouched is told what the pet was told, whether they are its owner or a friend. */
    private static InteractionResult handleDirectiveChange(Level level, AbstractPet pet, Player player) {
        if (!level.isClientSide()) {
            PetDirective next = pet.getPetDirective().next();
            pet.setPetDirective(next);
            player.displayClientMessage(next.message(pet), true);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /**
     * The owner takes the present the pet is carrying from its paws, instead of waiting for it to be brought. A click
     * on a pet that carries one is that and not the opening of its bag, as with a hand free it can only be.
     */
    private static InteractionResult handleClaimGift(Level level, AbstractPet pet, Player player) {
        if (!level.isClientSide()) {
            PetMind.post(pet, new Message.GiftClaimed(player.getUUID()));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /**
     * The owner, or a friend of theirs, gives a pet the praise it is asking for: the click is what it wants, instead of the
     * opening of its bag. Only the server knows the pet is asking, so a client takes the click as it would any other and the
     * server, which is told of it first, decides.
     */
    private static InteractionResult handlePraise(Level level, AbstractPet pet, Player player) {
        if (!level.isClientSide()) {
            PetMind.post(pet, new Message.Praised(player.getUUID()));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    private static InteractionResult handleOpenMenu(Level level, AbstractPet pet, Player player) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            Services.NETWORK.openPetMenu(serverPlayer, pet);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
}

