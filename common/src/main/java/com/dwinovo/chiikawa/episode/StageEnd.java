package com.dwinovo.chiikawa.episode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/** When a stage is over. */
public sealed interface StageEnd {
    Codec<StageEnd> CODEC = Type.CODEC.dispatch(StageEnd::type, type -> type.codec.codec());

    /**
     * @param ticks how long the stage has been going
     * @param done the roles that have done what the stage asks of them
     * @param bound the roles that have something to do
     * @return what becomes of the stage now
     */
    Progress check(int ticks, Set<String> done, Set<String> bound);

    Type type();

    /** What becomes of a stage: it goes on, the next one begins, or the episode is called off. */
    enum Progress {
        GOING_ON,
        OVER,
        FAILED
    }

    /**
     * After this long.
     *
     * @param ticks how long the stage lasts
     */
    record Time(int ticks) implements StageEnd {
        static final MapCodec<Time> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(Time::ticks)
        ).apply(instance, Time::new));

        @Override
        public Progress check(int lasted, Set<String> done, Set<String> bound) {
            return lasted >= ticks ? Progress.OVER : Progress.GOING_ON;
        }

        @Override
        public Type type() {
            return Type.TIME;
        }
    }

    /**
     * Once every role has done its part, such as walked up to another. If they have not in time the episode is off.
     *
     * @param withinTicks how long they have
     */
    record AllDone(int withinTicks) implements StageEnd {
        static final MapCodec<AllDone> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("within_ticks").forGetter(AllDone::withinTicks)
        ).apply(instance, AllDone::new));

        @Override
        public Progress check(int lasted, Set<String> done, Set<String> bound) {
            if (done.containsAll(bound)) {
                return Progress.OVER;
            }
            return lasted >= withinTicks ? Progress.FAILED : Progress.GOING_ON;
        }

        @Override
        public Type type() {
            return Type.ALL_DONE;
        }
    }

    /** The kinds of end, as a file names them. */
    enum Type implements StringRepresentable {
        TIME("time", Time.MAP_CODEC),
        ALL_DONE("all_done", AllDone.MAP_CODEC);

        static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends StageEnd> codec;

        Type(String name, MapCodec<? extends StageEnd> codec) {
            this.name = name;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
