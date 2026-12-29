package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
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

    /** @return which kind of entry this is, as a save says it */
    Type type();

    /** An entry as a save holds it. One whose item is no more, such as of a mod since taken out, does not read. */
    Codec<LedgerEntry> CODEC = Type.CODEC.dispatch("Type", LedgerEntry::type, type -> type.entry);

    /** The kinds of entry. */
    enum Type implements StringRepresentable {
        HANDED("handed", Handed.MAP_CODEC),
        KEEN("keen", Keen.MAP_CODEC);

        private static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends LedgerEntry> entry;

        Type(String name, MapCodec<? extends LedgerEntry> entry) {
            this.name = name;
            this.entry = entry;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /**
     * Something one pet has handed another and that one has not eaten. It goes back to the giver.
     *
     * @param owner who gave it
     * @param holder who was given it
     * @param stack what
     */
    record Handed(UUID owner, UUID holder, ItemStack stack) implements LedgerEntry {
        static final MapCodec<Handed> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("From").forGetter(Handed::owner),
            UUIDUtil.CODEC.fieldOf("To").forGetter(Handed::holder),
            ItemStack.CODEC.fieldOf("Stack").forGetter(Handed::stack)
        ).apply(instance, Handed::new));

        @Override
        public void undo(AbstractPet pet, boolean drop) {
            ItemStack left = drop ? stack.copy() : pet.pockets().stow(stack);
            if (!left.isEmpty() && pet.level() instanceof ServerLevel level) {
                pet.spawnAtLocation(level, left);
            }
        }

        @Override
        public Type type() {
            return Type.HANDED;
        }
    }

    /**
     * A pet made keen on work. It is as keen as it was before.
     *
     * @param owner the pet
     * @param until until when it was keen before
     */
    record Keen(UUID owner, long until) implements LedgerEntry {
        static final MapCodec<Keen> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("Pet").forGetter(Keen::owner),
            Codec.LONG.fieldOf("Until").forGetter(Keen::until)
        ).apply(instance, Keen::new));

        @Override
        public void undo(AbstractPet pet, boolean drop) {
            pet.setEagerUntil(until);
        }

        @Override
        public Type type() {
            return Type.KEEN;
        }
    }
}
