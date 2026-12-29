package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * One change an episode has made that is not to outlast it, as what is needed to put it back. Saved with the episode;
 * put back by the pet it is owed to, which is told so, and kept until that pet is there to be told.
 */
public sealed interface LedgerEntry {
    /** @return the pet it is put back for */
    UUID owner();

    /**
     * Puts it back. Server side.
     *
     * @param pet the pet it is owed to
     * @param drop whether the pet is going for good, so that a thing is left where it is rather than in its pockets
     */
    void undo(AbstractPet pet, boolean drop);

    CompoundTag save(HolderLookup.Provider registries);

    /** @return the entry a save holds, unless what it was about is no more, such as an item of a mod since taken out */
    static Optional<LedgerEntry> load(CompoundTag tag, HolderLookup.Provider registries) {
        return switch (tag.getString("Type")) {
            case "handed" -> ItemStack.parse(registries, tag.getCompound("Stack"))
                .map(stack -> new Handed(tag.getUUID("From"), tag.getUUID("To"), stack));
            case "keen" -> Optional.of(new Keen(tag.getUUID("Pet"), tag.getLong("Until")));
            default -> Optional.empty();
        };
    }

    /**
     * Something one pet has handed another and that one has not eaten. It goes back to the giver.
     *
     * @param owner who gave it
     * @param holder who was given it
     * @param stack what
     */
    record Handed(UUID owner, UUID holder, ItemStack stack) implements LedgerEntry {
        @Override
        public void undo(AbstractPet pet, boolean drop) {
            ItemStack left = drop ? stack.copy() : pet.pockets().stow(stack);
            if (!left.isEmpty()) {
                pet.spawnAtLocation((ServerLevel) pet.level(), left);
            }
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Type", "handed");
            tag.putUUID("From", owner);
            tag.putUUID("To", holder);
            tag.put("Stack", stack.save(registries));
            return tag;
        }
    }

    /**
     * A pet made keen on work. It is as keen as it was before.
     *
     * @param owner the pet
     * @param until until when it was keen before
     */
    record Keen(UUID owner, long until) implements LedgerEntry {
        @Override
        public void undo(AbstractPet pet, boolean drop) {
            pet.setEagerUntil(until);
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Type", "keen");
            tag.putUUID("Pet", owner);
            tag.putLong("Until", until);
            return tag;
        }
    }
}
