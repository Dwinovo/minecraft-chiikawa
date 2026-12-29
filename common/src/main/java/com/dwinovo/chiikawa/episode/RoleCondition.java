package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.task.FinishedSlip;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/**
 * Something a pet has to be, to be cast in a role. A role that is not bound has to go on being it, since that is all the
 * episode has of the pet.
 */
public sealed interface RoleCondition {
    Codec<RoleCondition> CODEC = Type.CODEC.dispatch(RoleCondition::type, type -> type.codec.codec());

    /** @return whether the pet is so now */
    boolean holds(AbstractPet pet, long gameTime);

    Type type();

    /** The pet is playing music. */
    record PlayingMusic() implements RoleCondition {
        static final MapCodec<PlayingMusic> MAP_CODEC = MapCodec.unit(new PlayingMusic());

        @Override
        public boolean holds(AbstractPet pet, long gameTime) {
            return pet.getMind().errands().playingMusic();
        }

        @Override
        public Type type() {
            return Type.PLAYING_MUSIC;
        }
    }

    /**
     * The pet has just finished a slip.
     *
     * @param slip the slip type it finished
     * @param withinTicks how long ago it may have finished it
     */
    record JustFinished(ResourceLocation slip, int withinTicks) implements RoleCondition {
        static final MapCodec<JustFinished> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("slip").forGetter(JustFinished::slip),
            ExtraCodecs.POSITIVE_INT.fieldOf("within_ticks").forGetter(JustFinished::withinTicks)
        ).apply(instance, JustFinished::new));

        @Override
        public boolean holds(AbstractPet pet, long gameTime) {
            return metBy(pet.getBrain().getMemory(InitMemory.LAST_FINISHED_SLIP.get()), gameTime);
        }

        /**
         * @param finished the last slip the pet finished, if it remembers one
         * @param gameTime the current game time
         */
        public boolean metBy(Optional<FinishedSlip> finished, long gameTime) {
            return finished
                .filter(last -> last.type().equals(slip) && gameTime - last.gameTime() <= withinTicks)
                .isPresent();
        }

        @Override
        public Type type() {
            return Type.FINISHED_SLIP;
        }
    }

    /** The kinds of condition, as a file names them. */
    enum Type implements StringRepresentable {
        PLAYING_MUSIC("playing_music", PlayingMusic.MAP_CODEC),
        FINISHED_SLIP("finished_slip", JustFinished.MAP_CODEC);

        static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends RoleCondition> codec;

        Type(String name, MapCodec<? extends RoleCondition> codec) {
            this.name = name;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
