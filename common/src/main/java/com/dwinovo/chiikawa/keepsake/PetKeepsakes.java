package com.dwinovo.chiikawa.keepsake;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.init.InitTag;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * What one pet knows of its keepsakes, the things of the {@code chiikawa:keepsake} tag that are its own: that it has
 * had one, and since when its bag has had none. Kept by the pet and saved with it, in its own NBT, so it goes with the
 * pet into its doll and out again.
 *
 * <p>A keepsake has its owner written on it, see {@link KeepsakeOwner}. What the pet is known by there is its id as it
 * was when it got its first, which it keeps: a pet brought back from its doll has another id and the same keepsakes.
 *
 * <p>Only what gives a pet a keepsake calls {@link #gain}, and only the sensor that looks in the pet's bag calls
 * {@link #look}.
 */
public final class PetKeepsakes {
    private static final String TAG = "Keepsakes";
    private static final String OWNER = "Owner";
    private static final String MISSING_SINCE = "MissingSince";

    private Optional<UUID> owner = Optional.empty();
    private OptionalLong missingSince = OptionalLong.empty();

    /** The pet is given something: if it is a keepsake, it is its own from now on and says so. */
    public void gain(AbstractPet pet, ItemStack stack) {
        if (!stack.is(InitTag.KEEPSAKE)) {
            return;
        }
        if (owner.isEmpty()) {
            owner = Optional.of(pet.getUUID());
        }
        stack.set(InitDataComponents.KEEPSAKE_OWNER.get(), new KeepsakeOwner(owner.get(), pet.getName()));
    }

    /** @return whether the stack is a keepsake, and this pet's */
    public boolean isOwn(ItemStack stack) {
        KeepsakeOwner written = stack.get(InitDataComponents.KEEPSAKE_OWNER.get());
        return written != null && stack.is(InitTag.KEEPSAKE) && owner.filter(written.pet()::equals).isPresent();
    }

    /** @return since which game time the pet's bag has had none of its keepsakes, if it has had one and has none now */
    public OptionalLong missingSince() {
        return missingSince;
    }

    /**
     * The pet looks in its bag.
     *
     * @param bag its backpack, what is in its hand included
     * @param now the game time
     * @return whether a keepsake it was missing is back
     */
    public boolean look(Container bag, long now) {
        if (owner.isEmpty()) {
            return false;
        }
        if (!holds(bag)) {
            if (missingSince.isEmpty()) {
                missingSince = OptionalLong.of(now);
            }
            return false;
        }
        boolean back = missingSince.isPresent();
        missingSince = OptionalLong.empty();
        return back;
    }

    private boolean holds(Container bag) {
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            if (isOwn(bag.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    public void save(CompoundTag tag) {
        owner.ifPresent(id -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID(OWNER, id);
            missingSince.ifPresent(since -> saved.putLong(MISSING_SINCE, since));
            tag.put(TAG, saved);
        });
    }

    public void load(CompoundTag tag) {
        CompoundTag saved = tag.getCompound(TAG);
        owner = saved.hasUUID(OWNER) ? Optional.of(saved.getUUID(OWNER)) : Optional.empty();
        missingSince = saved.contains(MISSING_SINCE, Tag.TAG_LONG)
            ? OptionalLong.of(saved.getLong(MISSING_SINCE)) : OptionalLong.empty();
    }
}
