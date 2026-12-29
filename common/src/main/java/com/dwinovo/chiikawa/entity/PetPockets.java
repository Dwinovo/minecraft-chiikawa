package com.dwinovo.chiikawa.entity;

import java.util.function.BooleanSupplier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * Where a pet puts away what it is given or finds. The backpack is one list of slots, but only some of them are room: slot
 * 0 is what the pet holds and slot 1 the bag it wears, and a thing put into either would change its job or take its bag's
 * place. So the room is the pet's own pockets, and the bag's ten while it wears a bag; {@link SimpleContainer#addItem}, which
 * fills any empty slot in order, is never used on a pet's backpack, this is.
 */
public final class PetPockets {
    private final SimpleContainer backpack;
    private final BooleanSupplier wearingBag;

    /**
     * @param backpack the pet's backpack, the hand and the bag's slot in it included
     * @param wearingBag whether the bag's own slots are there to use
     */
    public PetPockets(SimpleContainer backpack, BooleanSupplier wearingBag) {
        this.backpack = backpack;
        this.wearingBag = wearingBag;
    }

    /**
     * Puts the stack away as {@link SimpleContainer#addItem} does: into stacks of the same item first, then into empty slots.
     *
     * @param stack what to put away; left as it is
     * @return what did not fit, empty if all of it did
     */
    public ItemStack stow(ItemStack stack) {
        ItemStack left = stack.copy();
        join(left);
        fill(left);
        return left;
    }

    /**
     * As {@link #stow(ItemStack)}, but what finds no stack to join goes where something has just been taken from, if that
     * is a pocket and empty now, before any other slot.
     *
     * @param stack what to put away; left as it is
     * @param vacated the slot something was taken from
     * @return what did not fit, empty if all of it did
     */
    public ItemStack stow(ItemStack stack, int vacated) {
        ItemStack left = stack.copy();
        join(left);
        if (vacated >= start() && vacated < end()) {
            fill(left, vacated);
        }
        fill(left);
        return left;
    }

    /** Moves what it can of the stack into the stacks of the same item there are. */
    private void join(ItemStack left) {
        int end = end();
        for (int slot = start(); slot < end && !left.isEmpty(); slot++) {
            ItemStack held = backpack.getItem(slot);
            if (!held.isEmpty() && ItemStack.isSameItemSameComponents(held, left)) {
                int moved = Math.min(left.getCount(), capacityOf(held) - held.getCount());
                if (moved > 0) {
                    held.grow(moved);
                    left.shrink(moved);
                    backpack.setChanged();
                }
            }
        }
    }

    /** Moves what it can of the stack into empty slots. */
    private void fill(ItemStack left) {
        int end = end();
        for (int slot = start(); slot < end && !left.isEmpty(); slot++) {
            fill(left, slot);
        }
    }

    private void fill(ItemStack left, int slot) {
        if (!left.isEmpty() && backpack.getItem(slot).isEmpty()) {
            backpack.setItem(slot, left.split(Math.min(left.getCount(), capacityOf(left))));
        }
    }

    /**
     * @param stack something to put away
     * @return how many of it {@link #stow} would take, up to all of it
     */
    public int roomFor(ItemStack stack) {
        int room = 0;
        for (int slot = start(); slot < end() && room < stack.getCount(); slot++) {
            ItemStack held = backpack.getItem(slot);
            if (held.isEmpty()) {
                room += capacityOf(stack);
            } else if (ItemStack.isSameItemSameComponents(held, stack)) {
                room += capacityOf(held) - held.getCount();
            }
        }
        return Math.min(room, stack.getCount());
    }

    /** How much of this kind a slot holds, full. */
    private int capacityOf(ItemStack stack) {
        return Math.min(backpack.getMaxStackSize(), stack.getMaxStackSize());
    }

    private static int start() {
        return AbstractPet.BAG_SLOT + 1;
    }

    private int end() {
        return wearingBag.getAsBoolean() ? AbstractPet.FULL_BACKPACK_SIZE : AbstractPet.BACKPACK_SIZE;
    }
}
