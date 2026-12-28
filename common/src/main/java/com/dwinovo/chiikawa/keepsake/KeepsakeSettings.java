package com.dwinovo.chiikawa.keepsake;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.KeepsakeSettingsData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * How a pet misses a keepsake that is gone from its bag, loaded from
 * {@code data/<namespace>/pet_keepsake/<id>.json} by {@link #KIND}. For its first days without it the pet has it on its
 * mind all the time; after that it only now and then remembers, and never stops while the thing is gone.
 *
 * @param searchDays for how many Minecraft days it goes on looking all the time
 * @param thoughtTicks how long it looks for each time it remembers after that; longer than the sensor takes to look
 *                     round again
 * @param rememberChance the chance that it remembers, each time the sensor looks round, after those days
 * @param sightRadius how far off, in blocks, it sees its keepsake lying
 */
public record KeepsakeSettings(int searchDays, int thoughtTicks, float rememberChance, int sightRadius) {
    public static final Codec<KeepsakeSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("search_days").forGetter(KeepsakeSettings::searchDays),
        ExtraCodecs.intRange(40, 24000).fieldOf("thought_ticks").forGetter(KeepsakeSettings::thoughtTicks),
        Codec.floatRange(0.0F, 1.0F).fieldOf("remember_chance").forGetter(KeepsakeSettings::rememberChance),
        ExtraCodecs.intRange(1, 64).fieldOf("sight_radius").forGetter(KeepsakeSettings::sightRadius)
    ).apply(instance, KeepsakeSettings::new));

    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "keepsake");

    public static final DataKind<KeepsakeSettings> KIND = DataKind
        .serverData("keepsake", "pet_keepsake", FileFormat.of(KeepsakeSettings.CODEC))
        .oneFile(FILE, "pets do not look for what they miss")
        .defaults(KeepsakeSettingsData::all)
        .build();

    /** @return what the server loaded, or nothing without a file of it */
    public static Optional<KeepsakeSettings> current() {
        return KIND.slot().one();
    }
}
