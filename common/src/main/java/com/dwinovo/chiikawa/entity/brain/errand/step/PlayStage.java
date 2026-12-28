package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.beat.PartPlayer;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepTag;
import com.dwinovo.chiikawa.episode.Episode;
import com.dwinovo.chiikawa.episode.EpisodePart;
import com.dwinovo.chiikawa.episode.RoleAction;
import java.util.Optional;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * One pet's role in one stage of an episode, for as long as the stage lasts: it walks up to whom the role says, or else
 * stands where it is; it carries on as the role says, holding its pose and playing its beats (see {@link PartPlayer}); it
 * does the role's parts when their time comes; and it keeps its eyes on its companion. It tells the episode once it has
 * done what the stage asks of it. Done when the episode goes on to another stage or is played out; gives up if the episode
 * is called off, if it cannot get to whom it walks to, or if it cannot do a part. Always interruptible.
 */
public final class PlayStage implements Step {
    private final RoleRun run;
    private final int stage;
    private RoleAction action = RoleAction.NONE;
    private Optional<RoleAction.Acting> acting = Optional.empty();
    @Nullable
    private PartPlayer part;
    private long startedAt;
    private boolean arrived;
    private int partsDone;
    private boolean reported;

    /**
     * @param run the role
     * @param stage which stage
     */
    public PlayStage(RoleRun run, int stage) {
        this.run = run;
        this.stage = stage;
    }

    @Override
    public void begin(Handle handle) {
        LiveHandle live = LiveHandle.of(handle);
        startedAt = handle.now();
        handle.stopWalking();
        if (stage != Episode.CASTING) {
            action = run.offer().definition().stages().get(stage).actionOf(run.offer().role());
        }
        acting = action.actingOf(live.pet().getType().builtInRegistryHolder());
        acting.ifPresent(script -> part = PartPlayer.begin(live.pet(), script, startedAt));
        action.approach().ifPresent(approach -> new Goal.Creature(run.offer().cast().get(approach.to()))
            .walkTo(live, run.speed(), approach.distance()));
        arrived = action.approach().isEmpty();
    }

    @Override
    public StepStatus tick(Handle handle) {
        LiveHandle live = LiveHandle.of(handle);
        AbstractPet pet = live.pet();
        Episode episode = run.episode(live).orElse(null);
        if (episode == null) {
            return StepStatus.gaveUp("called_off");
        }
        if (episode.stage() != stage) {
            return StepStatus.DONE;
        }
        live.creature(run.offer().companion()).ifPresent(handle::lookAt);
        if (!arrived) {
            RoleAction.Approach approach = action.approach().orElseThrow();
            AbstractPet to = live.creature(run.offer().cast().get(approach.to())).filter(AbstractPet.class::isInstance)
                .map(AbstractPet.class::cast).orElse(null);
            if (to == null) {
                return StepStatus.gaveUp("gone");
            }
            if (pet.blockPosition().distManhattan(to.blockPosition()) <= approach.distance() + run.arriveMargin()) {
                arrived = true;
                handle.stopWalking();
            } else if (!handle.walking()) {
                return StepStatus.gaveUp("unreachable");
            }
        }
        if (part != null) {
            part.tick(pet, handle.now());
        }
        while (partsDone < action.parts().size()) {
            EpisodePart next = action.parts().get(partsDone);
            if (handle.now() - startedAt < next.afterTicks()) {
                break;
            }
            if (!next.perform(pet, episode)) {
                return StepStatus.gaveUp("cannot");
            }
            partsDone++;
        }
        if (!reported && stage != Episode.CASTING && arrived && partsDone == action.parts().size()) {
            episode.done(run.offer().role());
            reported = true;
        }
        return StepStatus.RUNNING;
    }

    @Override
    public StepStatus onMessage(Handle handle, Message message) {
        return run.hear(message, "called_off");
    }

    @Override
    public void release(Handle handle) {
        if (part != null) {
            part.end(LiveHandle.of(handle).pet());
        }
        handle.stopWalking();
    }

    @Override
    public String performance() {
        return acting.flatMap(RoleAction.Acting::pose).orElse("");
    }

    @Override
    public boolean holdsGaze() {
        return true;
    }

    @Override
    public Set<StepTag> tags() {
        return acting.isPresent() ? Set.of(StepTag.IN_SCENE) : Set.of();
    }
}
