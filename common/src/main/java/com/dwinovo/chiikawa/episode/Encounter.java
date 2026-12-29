package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * The {@code ENCOUNTER} memory: an episode a pet has thought of playing with others it saw. Written by the sensor with a
 * short expiry, and only while the pet is in no episode; the pet that acts on it lets it go when its part is over. Not
 * saved.
 *
 * <p>Carries the definition itself rather than only its id, so a data pack reloaded halfway through does not change what
 * the pets are in the middle of.
 *
 * @param id the episode's id
 * @param definition the episode
 * @param cast the pets it was thought of with, by role, the thinker included
 */
public record Encounter(ResourceLocation id, EpisodeDefinition definition, Map<String, AbstractPet> cast) {
}
