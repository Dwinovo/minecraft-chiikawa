package com.dwinovo.chiikawa.episode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;

/**
 * One stretch of an episode.
 *
 * @param until when it is over
 * @param roles what each role does in it; a role left out stays where it is
 */
public record EpisodeStage(StageEnd until, Map<String, RoleAction> roles) {
    public static final Codec<EpisodeStage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        StageEnd.CODEC.fieldOf("until").forGetter(EpisodeStage::until),
        Codec.unboundedMap(Codec.STRING, RoleAction.CODEC).fieldOf("roles").forGetter(EpisodeStage::roles)
    ).apply(instance, EpisodeStage::new));

    public EpisodeStage {
        roles = Map.copyOf(roles);
    }

    /** @return what the role does in it */
    public RoleAction actionOf(String role) {
        return roles.getOrDefault(role, RoleAction.NONE);
    }

    /** @return whether it is a performance: somebody carries on in it, so from here on the episode has been played */
    public boolean performed() {
        return roles.values().stream().anyMatch(action -> !action.acting().isEmpty());
    }
}
