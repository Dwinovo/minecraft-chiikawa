package com.dwinovo.chiikawa.entity;

import com.dwinovo.chiikawa.item.BagItem;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** A view of equipment followed by storage, with the same insertion rules for menus and automation. */
public final class PetInventory extends CompoundContainer {
    public static final int MAINHAND_SLOT = 0;
    public static final int BAG_SLOT = 1;
    public static final int FIRST_POCKET = BAG_SLOT + 1;

    PetInventory(Container hand, Container chest, Container pockets) {
        super(new CompoundContainer(hand, chest), pockets);
    }

    /** The client receives the contents in menu packets, even when the entity is out of view. */
    public static PetInventory clientMenu() {
        return new PetInventory(new SimpleContainer(1), new SimpleContainer(1), new SimpleContainer(AbstractPet.FULL_BACKPACK_SIZE));
    }

    public boolean isWearingBag() {
        return BagItem.isBag(getItem(BAG_SLOT));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == BAG_SLOT) {
            return BagItem.isBag(stack);
        }
        return slot < FIRST_POCKET + AbstractPet.BACKPACK_SIZE || isWearingBag();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        // A single-item container normally splits the stack in place. Unequipping must go through the mob.
        if (slot < FIRST_POCKET) {
            ItemStack equipped = getItem(slot);
            if (!equipped.isEmpty() && amount >= equipped.getCount()) {
                setItem(slot, ItemStack.EMPTY);
                return equipped;
            }
        }
        return super.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return slot < FIRST_POCKET ? removeItem(slot, Integer.MAX_VALUE) : super.removeItemNoUpdate(slot);
    }

    @Override
    public void clearContent() {
        // Empty storage before removing the bag, so clearing the inventory cannot spill its contents.
        removeItemNoUpdate(MAINHAND_SLOT);
        for (int slot = getContainerSize() - 1; slot >= BAG_SLOT; slot--) {
            removeItemNoUpdate(slot);
        }
    }
}
