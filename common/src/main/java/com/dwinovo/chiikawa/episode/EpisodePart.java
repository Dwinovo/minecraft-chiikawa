package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.constraint.PetConstraints;
import com.dwinovo.chiikawa.entity.brain.constraint.PetOwnership;
import com.dwinovo.chiikawa.entity.brain.errand.run.Routine;
import com.dwinovo.chiikawa.entity.brain.errand.step.AtOnce;
import com.dwinovo.chiikawa.entity.brain.errand.step.Buy;
import com.dwinovo.chiikawa.entity.brain.errand.step.Goal;
import com.dwinovo.chiikawa.entity.brain.errand.step.WalkTo;
import com.dwinovo.chiikawa.entity.interact.PetInteractHandler;
import com.dwinovo.chiikawa.init.InitTag;
import com.dwinovo.chiikawa.shop.NearestShop;
import com.dwinovo.chiikawa.shop.Wallet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * An effect a role has on the world in a stage, the way work actions are what a job does to it. The pet that plays the
 * role does it, to itself and its own things. Whatever a part changes that is not meant to outlast the episode it writes
 * in the episode's ledger, so that however the episode ends it is put back.
 *
 * <p>A part also says what it needs of a pet, which is what decides who is cast: there is no rule for a role beside what
 * its parts ask.
 */
public sealed interface EpisodePart {
    Codec<EpisodePart> CODEC = Type.CODEC.dispatch(EpisodePart::type, type -> type.codec);

    /** @return how many ticks into the stage the pet does it */
    int afterTicks();

    /**
     * @param provided what the earlier parts of the role get the pet, which it need not have beforehand
     * @return whether the pet has what it takes to do it, which it has to be cast
     */
    default boolean able(AbstractPet pet, List<ItemStack> provided) {
        return true;
    }

    /** @return what doing it gets the pet, for the later parts of the role */
    default Optional<ItemStack> provides() {
        return Optional.empty();
    }

    /**
     * @return the steps the pet does it in, on the server; one that gives up, the pet could not, and the episode is off
     */
    Routine steps(Turn turn);

    Type type();

    /**
     * A part to be done.
     *
     * @param pet who does it
     * @param episode the episode it is part of
     * @param speed how fast the pet walks, for a part that takes it somewhere
     * @param arriveMargin how much further than a walk's distance it may stand and still have arrived
     */
    record Turn(AbstractPet pet, Episode episode, float speed, int arriveMargin) {
    }

    /** A part done where the pet stands, at once. */
    sealed interface OnTheSpot extends EpisodePart {
        /**
         * The pet does it.
         *
         * @return whether it could
         */
        boolean perform(AbstractPet pet, Episode episode);

        @Override
        default Routine steps(Turn turn) {
            return Routine.single(new AtOnce(() -> perform(turn.pet(), turn.episode())));
        }
    }

    /**
     * The pet goes to the shop nearest it that sells the thing, and buys one for itself to carry. It is only cast if
     * there is such a shop within its reach, and it has the money and the room.
     *
     * @param item what, by item id
     * @param distance how close, in blocks, the walk takes the pet to the counter
     */
    record Purchase(Item item, int distance, int afterTicks) implements EpisodePart {
        static final MapCodec<Purchase> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Purchase::item),
            ExtraCodecs.POSITIVE_INT.fieldOf("distance").forGetter(Purchase::distance),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after_ticks", 0).forGetter(Purchase::afterTicks)
        ).apply(instance, Purchase::new));

        @Override
        public boolean able(AbstractPet pet, List<ItemStack> provided) {
            return NearestShop.of(pet).filter(shop -> shop.catalog().sale(item)
                    .filter(entry -> Wallet.count(pet.getBackpack()) >= entry.buy()
                        && pet.pockets().roomFor(new ItemStack(item, entry.count())) >= entry.count())
                    .isPresent())
                .filter(shop -> PetConstraints.anchorOf(pet, PetOwnership.of(pet))
                    .admits(GlobalPos.of(pet.level().dimension(), shop.getBlockPos()), true))
                .isPresent();
        }

        @Override
        public Optional<ItemStack> provides() {
            return Optional.of(new ItemStack(item));
        }

        @Override
        public Routine steps(Turn turn) {
            Optional<BlockPos> shop = NearestShop.of(turn.pet()).map(BlockEntity::getBlockPos);
            if (shop.isEmpty()) {
                return Routine.single(new AtOnce(() -> false));
            }
            BlockPos counter = shop.get();
            // A walk that finds no way is tried again for as long as the episode may last, which is what ends it.
            int patience = turn.episode().definition().maxTicks();
            return Routine.of(
                Routine.step(() -> new WalkTo(new Goal.Place(counter), turn.speed(), distance,
                    distance + turn.arriveMargin(), patience, patience)),
                Routine.step(() -> new Buy(counter, Buy.Choice.of(item))));
        }

        @Override
        public Type type() {
            return Type.BUY;
        }
    }

    /**
     * The pet takes one of something out of its pockets and hands it to another role. Until that pet has eaten it the
     * episode holds it: however the episode ends, what is not eaten goes back.
     *
     * @param item what, by item id or {@code #tag}; looked for in the pet's pockets, never the tool in its hand or the bag
     *             on its back
     * @param to the role it is handed to
     */
    record HandOver(ExtraCodecs.TagOrElementLocation item, String to, int afterTicks) implements OnTheSpot {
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
        public boolean able(AbstractPet pet, List<ItemStack> provided) {
            return provided.stream().anyMatch(this::matches) || slot(pet).isPresent();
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

        /** A keepsake is never handed over, whatever else it is. */
        private OptionalInt slot(AbstractPet pet) {
            SimpleContainer backpack = pet.getBackpack();
            for (int slot = AbstractPet.BAG_SLOT + 1; slot < backpack.getContainerSize(); slot++) {
                ItemStack stack = backpack.getItem(slot);
                if (matches(stack) && !stack.is(InitTag.KEEPSAKE)) {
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
    record Eat(int afterTicks) implements OnTheSpot {
        static final MapCodec<Eat> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after_ticks", 0).forGetter(Eat::afterTicks)
        ).apply(instance, Eat::new));

        @Override
        public boolean perform(AbstractPet pet, Episode episode) {
            Optional<ItemStack> food = episode.takeHanded(pet.getUUID());
            food.ifPresent(eaten -> {
                pet.heal(PetInteractHandler.FEED_HEAL);
                pet.playSound(pet.getEatingSound(eaten), 1.0F, 1.0F);
            });
            return food.isPresent();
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
    record Eagerness(int ticks, boolean outcome, int afterTicks) implements OnTheSpot {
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

    /**
     * The pet is given something, which is what comes of the episode: it keeps it however the episode ends from then on,
     * so it is not written in the ledger. What does not fit in its bag is left at its feet. A keepsake is its own from
     * then on, see {@code PetKeepsakes}.
     *
     * @param item what, by item id
     */
    record Reward(Item item, int afterTicks) implements OnTheSpot {
        static final MapCodec<Reward> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Reward::item),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after_ticks", 0).forGetter(Reward::afterTicks)
        ).apply(instance, Reward::new));

        @Override
        public boolean perform(AbstractPet pet, Episode episode) {
            ItemStack gained = new ItemStack(item);
            pet.keepsakes().gain(pet, gained);
            pet.stowOrDrop(gained);
            return true;
        }

        @Override
        public Type type() {
            return Type.REWARD;
        }
    }

    /** The kinds of part, as a file names them. */
    enum Type implements StringRepresentable {
        BUY("buy", Purchase.MAP_CODEC),
        HAND_OVER("hand_over", HandOver.MAP_CODEC),
        EAT("eat", Eat.MAP_CODEC),
        EAGERNESS("eagerness", Eagerness.MAP_CODEC),
        REWARD("reward", Reward.MAP_CODEC);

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
