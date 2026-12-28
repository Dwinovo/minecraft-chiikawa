package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import com.dwinovo.chiikawa.entity.brain.errand.view.RoleOffer;
import com.dwinovo.chiikawa.episode.Episode;
import com.dwinovo.chiikawa.episode.EpisodeSeat;
import com.dwinovo.chiikawa.episode.Episodes;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;

/**
 * The lead takes up the episode it thought of: the episode begins, the lead takes its place in it, and the others are
 * asked. Gives up if one of them is gone. Done in the tick it takes, so it is never cut half way.
 */
public final class OpenEpisode implements Step {
    private final RoleRun run;

    /** @param run the role */
    public OpenEpisode(RoleRun run) {
        this.run = run;
    }

    @Override
    public void begin(Handle handle) {
    }

    @Override
    public StepStatus tick(Handle handle) {
        LiveHandle live = LiveHandle.of(handle);
        RoleOffer offer = run.offer();
        Map<String, AbstractPet> cast = new LinkedHashMap<>();
        for (Map.Entry<String, UUID> member : offer.cast().entrySet()) {
            AbstractPet pet = live.creature(member.getValue()).filter(AbstractPet.class::isInstance)
                .map(AbstractPet.class::cast).orElse(null);
            if (pet == null) {
                return StepStatus.gaveUp("gone");
            }
            cast.put(member.getKey(), pet);
        }
        Episode episode = Episodes.of((ServerLevel) live.pet().level())
            .begin(offer.definitionId(), offer.definition(), cast, offer.role());
        run.opened(episode.id());
        live.pet().getMind().takeSeat(new EpisodeSeat(episode.id(), offer.role()));
        return StepStatus.DONE;
    }
}
