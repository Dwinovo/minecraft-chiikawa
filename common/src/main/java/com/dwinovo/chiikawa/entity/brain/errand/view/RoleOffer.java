package com.dwinovo.chiikawa.entity.brain.errand.view;

import com.dwinovo.chiikawa.episode.EpisodeDefinition;
import com.dwinovo.chiikawa.episode.EpisodeRole;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

/**
 * A role a pet could play now, as the pet's view of it: one in an episode it has thought of setting off, or the one it
 * has taken in an episode under way. The other pets are kept by their ids, since they move and a plan must not hold on to
 * an entity.
 *
 * @param definitionId the episode's id
 * @param definition the episode
 * @param role the role
 * @param episode the episode under way, or nothing for one the pet has only thought of
 * @param cast the pets in it, by role
 */
public record RoleOffer(ResourceLocation definitionId, EpisodeDefinition definition, String role, Optional<UUID> episode,
        Map<String, UUID> cast) {
    public RoleOffer {
        cast = Map.copyOf(cast);
    }

    /** @return whether this is the role of the pet the episode is set off by */
    public boolean leads() {
        return role.equals(definition.trigger().lead());
    }

    /** @return the role as the definition has it */
    public EpisodeRole played() {
        return definition.role(role);
    }

    /** @return the pet this role has its eyes on */
    public UUID companion() {
        return cast.get(definition.companionOf(role));
    }
}
