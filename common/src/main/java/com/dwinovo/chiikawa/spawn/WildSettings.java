package com.dwinovo.chiikawa.spawn;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.ExtraCodecs;

/**
 * How long a wild pet lingers, loaded from {@code data/<namespace>/pet_wild/wild.json} by
 * {@link WildSettingsLoader}: one file for the whole mod, so a pack can replace it outright.
 * Read by {@link WildLeaving}.
 *
 * <p>Server-side only. With no file loaded no wild pet ever leaves.
 *
 * @param lingerTicks how long a wild pet with no owner has to have been in the world before it may leave
 */
public record WildSettings(int lingerTicks) {
    public static final Codec<WildSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ExtraCodecs.POSITIVE_INT.fieldOf("linger_ticks").forGetter(WildSettings::lingerTicks)
    ).apply(instance, WildSettings::new));

    private static volatile Optional<WildSettings> current = Optional.empty();

    /** @return how long a wild pet lingers, or nothing when no data pack says */
    public static Optional<WildSettings> current() {
        return current;
    }

    /** Replaces them, as a data pack reload does. Public so an in-game case can try other settings. */
    public static void replace(Optional<WildSettings> settings) {
        current = settings;
    }
}
