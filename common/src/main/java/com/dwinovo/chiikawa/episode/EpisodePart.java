package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.interact.PetInteractHandler;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.OptionalInt;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumables;

/**
 * An effect a role has on the world in a stage, the way work actions are what a job does to it. The pet that plays the
 * role does it, to itself and its own things. Whatever a part changes that is not meant to outlast the episode it writes
 * in the episode's ledger, so that however the episode ends it is put back.
 */
public sealed interface EpisodePart {
    Codec<EpisodePart> CODEC = Type.CODEC.dispatch(EpisodePart::type, type -> type.codec);

    /** @return how many ticks into the stage the pet does it */
    int afterTicks();

    /** @return whether the pet has what it takes to do it, which it has to be cast */
    default boolean able(AbstractPet pet) {
        return true;
    }

    /**
     * The pet does it. Server side.
     *
     * @param episode the episode it is part of
     * @return whether it could; if not, the episode is off
     */
    boolean perform(AbstractPet pet, Episode episode);

    Type type();

    /**
     * The pet takes one of something out of its pockets and hands it to another role. Until that pet has eaten it the
     * episode holds it: however the episode ends, what is not eaten goes back.
     *
     * @param item what, by item id or {@code #tag}; looked for in the pet's pockets, never the tool in its hand or the bag
     *             on its back
     * @param to the role it is handed to
     */
    record HandOver(ExtraCodecs.TagOrElementLocation item, String to, int afterTicks) implements EpisodePart {
        static final MapCodec<HandOver> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.TAG_OR_ELEMENT_ID.fieldOf("item").forGetter(HandOver::item),
            Codec.STRING.fieldOf("to").forGetter(HandOver::to),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after_ticks", 0).forGetter(HandOver::afterTicks)
        ).apply(instance, HandOver::new));

        /** Whether this is what is handed over. */
        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && PetNames.names(item, stack.getItemHolder(), Registries.ITEM);
        }

        @Override
        public boolean able(AbstractPet pet) {
            return slot(pet).isPresent();
        }

        @Override
        public boolean perform(AbstractPet pet, Episode episode) {
            OptionalInt slot = slot(pet);
            if (slot.isEmpty()) {
                return false;
            }
            episode.record(new LedgerEntry.Handed(pet.getUUID(), episode.member(to),
                pet.getBackpack().removeItem(slot.getAsInt(), 1)));
            return true;
        }

        private OptionalInt slot(AbstractPet pet) {
            SimpleContainer backpack = pet.getBackpack();
            for (int slot = AbstractPet.BAG_SLOT + 1; slot < backpack.getContainerSize(); slot++) {
                if (matches(backpack.getItem(slot))) {
                    return OptionalInt.of(slot);
                }
            }
            return OptionalInt.empty();
        }

        @Override
        public Type type() {
            return Type.HAND_OVER;
        }
    }

    /** The pet eats what it has been handed, which is worth what a snack from its owner is. Eaten is not put back. */
    record Eat(int afterTicks) implements EpisodePart {
        static final MapCodec<Eat> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after_ticks", 0).forGetter(Eat::afterTicks)
        ).apply(instance, Eat::new));

        @Override
        public boolean perform(AbstractPet pet, Episode episode) {
            episode.takeHanded(pet.getUUID()).ifPresent(food -> {
                pet.heal(PetInteractHandler.FEED_HEAL);
                pet.playSound(food.getOrDefault(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD).sound().value(),
                    1.0F, 1.0F);
            });
            return true;
        }

        @Override
        public Type type() {
            return Type.EAT;
        }
    }

    /**
     * The pet is keen on work for a while, as after a proper meal.
     *
     * @param ticks for how long
     * @param outcome whether it stays when the episode is over, rather than passing with it
     */
    record Eagerness(int ticks, boolean outcome, int afterTicks) implements EpisodePart {
        static final MapCodec<Eagerness> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(Eagerness::ticks),
            Codec.BOOL.optionalFieldOf("outcome", false).forGetter(Eagerness::outcome),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after_ticks", 0).forGetter(Eagerness::afterTicks)
        ).apply(instance, Eagerness::new));

        @Override
        public boolean perform(AbstractPet pet, Episode episode) {
            long before = pet.eagerUntil();
            pet.feedDish(ticks);
            if (!outcome) {
                episode.record(new LedgerEntry.Keen(pet.getUUID(), before));
            }
            return true;
        }

        @Override
        public Type type() {
            return Type.EAGERNESS;
        }
    }

    /** The kinds of part, as a file names them. */
    enum Type implements StringRepresentable {
        HAND_OVER("hand_over", HandOver.MAP_CODEC),
        EAT("eat", Eat.MAP_CODEC),
        EAGERNESS("eagerness", Eagerness.MAP_CODEC);

        static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends EpisodePart> codec;

        Type(String name, MapCodec<? extends EpisodePart> codec) {
            this.name = name;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
