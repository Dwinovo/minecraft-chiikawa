package com.dwinovo.chiikawa.episode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

/**
 * What sets an episode off. It names the {@link #lead} role, the one the pet that set it off plays; the others are
 * cast from the pets around it.
 */
public sealed interface EpisodeTrigger {
    Codec<EpisodeTrigger> CODEC = Type.CODEC.dispatch(EpisodeTrigger::type, type -> type.codec.codec());

    /** @return the role of the pet the episode is set off by */
    String lead();

    /** @return how near, in blocks, the others have to be to that pet to be cast; a pet only sees others within 16 */
    double noticeDistance();

    Type type();

    /**
     * A pet looking round sees pets it could play this with, and now and then thinks of doing so. Whether it does is up
     * to its errands: the episode begins as it takes it up.
     *
     * @param lead the role of the pet that thinks of it
     * @param chance the chance, each time it looks around, that it does
     * @param noticeDistance how near the others have to be
     */
    record Encounter(String lead, float chance, double noticeDistance) implements EpisodeTrigger {
        static final MapCodec<Encounter> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("lead").forGetter(Encounter::lead),
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(Encounter::chance),
            Codec.doubleRange(0.0, Double.MAX_VALUE).fieldOf("notice_distance").forGetter(Encounter::noticeDistance)
        ).apply(instance, Encounter::new));

        @Override
        public Type type() {
            return Type.ENCOUNTER;
        }
    }

    /** The kinds of trigger, as a file names them. */
    enum Type implements StringRepresentable {
        ENCOUNTER("encounter", Encounter.MAP_CODEC);

        static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;
        private final MapCodec<? extends EpisodeTrigger> codec;

        Type(String name, MapCodec<? extends EpisodeTrigger> codec) {
            this.name = name;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
