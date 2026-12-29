package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.happening.Happening;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/**
 * What of the {@link Happening}s sets an episode off, see {@link EpisodeTrigger.OnHappening}. The episodes are gone
 * through in id order, and the first that the chance and the casting let begin is the one: a pet plays one at a time.
 */
public final class EpisodeHappenings {
    private EpisodeHappenings() {
    }

    /** Has the pet it happened to take up the episode it sets off, if there is one and the others can be found. */
    public static void heard(Happening happening) {
        AbstractPet pet = happening.pet();
        if (!(pet.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        for (Map.Entry<ResourceLocation, EpisodeDefinition> entry : EpisodeDefinitions.all().entrySet()) {
            EpisodeDefinition definition = entry.getValue();
            if (!(definition.trigger() instanceof EpisodeTrigger.OnHappening trigger)
                    || !trigger.happening().matches(happening) || pet.getRandom().nextFloat() >= trigger.chance()) {
                continue;
            }
            Optional<Map<String, AbstractPet>> cast = Casting.around(entry.getKey(), definition, pet, now);
            if (cast.isPresent()) {
                Episode episode = Episodes.of(level).begin(entry.getKey(), definition, cast.get(), trigger.lead());
                PetMind.post(pet, new Message.RoleGiven(episode.id(), trigger.lead()));
                return;
            }
        }
    }
}
