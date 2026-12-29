package com.dwinovo.chiikawa.episode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * A pet's place in an episode under way: which one, and which role. Held by the pet's mind and saved with the pet, so
 * that a loaded pet takes its place again.
 *
 * @param episode the episode under way
 * @param role the role the pet plays in it
 */
public record EpisodeSeat(UUID episode, String role) {
    public static final Codec<EpisodeSeat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        UUIDUtil.CODEC.fieldOf("Id").forGetter(EpisodeSeat::episode),
        Codec.STRING.fieldOf("Role").forGetter(EpisodeSeat::role)
    ).apply(instance, EpisodeSeat::new));
}
