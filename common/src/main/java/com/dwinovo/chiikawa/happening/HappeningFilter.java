package com.dwinovo.chiikawa.happening;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/**
 * Which happenings a data file is about: the kind of happening, and what of it has to be so. Named in a file by its
 * {@code type}; another thing to listen for is another kind here, and whatever listens needs no change.
 */
public sealed interface HappeningFilter {
    Codec<HappeningFilter> CODEC = Type.CODEC.dispatch(HappeningFilter::type, type -> type.codec.codec());

    /** @return whether this is one of them */
    boolean matches(Happening happening);

    Type type();

    /**
     * A pet heard that it passed one grade of one licence.
     *
     * @param licence the qualification
     * @param rank the grade, as the licence calls it, see {@link Happening.PassedExam}
     */
    record PassedExam(ResourceLocation licence, int rank) implements HappeningFilter {
        static final MapCodec<PassedExam> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("licence").forGetter(PassedExam::licence),
            ExtraCodecs.POSITIVE_INT.fieldOf("rank").forGetter(PassedExam::rank)
        ).apply(instance, PassedExam::new));

        @Override
        public boolean matches(Happening happening) {
            return happening instanceof Happening.PassedExam passed && passed.licence().equals(licence)
                && passed.rank() == rank;
        }

        @Override
        public Type type() {
            return Type.PASSED_EXAM;
        }
    }

    /** The kinds of filter, as a file names them. */
    enum Type implements StringRepresentable {
        PASSED_EXAM("passed_exam", PassedExam.MAP_CODEC);

        static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends HappeningFilter> codec;

        Type(String name, MapCodec<? extends HappeningFilter> codec) {
            this.name = name;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
