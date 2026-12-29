package com.dwinovo.chiikawa.spawn;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.WildSettingsData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * How long a wild pet lingers, loaded from {@code data/<namespace>/pet_wild/wild.json}:
 * one file for the whole mod, so a pack can replace it outright.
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

    /** The one file the settings are in. */
    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "wild");
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<WildSettings> KIND = DataKind
        .serverData("wild", "pet_wild", FileFormat.of(WildSettings.CODEC))
        .oneFile(FILE, "wild pets never leave")
        .defaults(WildSettingsData::all)
        .build();

    /** @return how long a wild pet lingers, or nothing when no data pack says */
    public static Optional<WildSettings> current() {
        return KIND.slot().one();
    }
}
