package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Routine;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import com.dwinovo.chiikawa.entity.brain.errand.view.RoleOffer;
import com.dwinovo.chiikawa.episode.Episode;
import com.dwinovo.chiikawa.episode.Episodes;
import com.dwinovo.chiikawa.init.InitMemory;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * One pet's playing of its role: which episode under way it is in, and the walk it is told. Made with the routine of a
 * role and shared by its steps, and the routine's release lets go of it: an episode still under way is off.
 */
public final class RoleRun {
    private final RoleOffer offer;
    private final float speed;
    private final int arriveMargin;
    /** The episode under way; none until the lead has opened it. */
    @Nullable
    private UUID episode;

    /**
     * @param offer the role
     * @param speed how fast the pet walks up to another
     * @param arriveMargin how much further than the role's distance it may stand and still have arrived
     */
    public RoleRun(RoleOffer offer, float speed, int arriveMargin) {
        this.offer = offer;
        this.speed = speed;
        this.arriveMargin = arriveMargin;
        this.episode = offer.episode().orElse(null);
    }

    RoleOffer offer() {
        return offer;
    }

    float speed() {
        return speed;
    }

    int arriveMargin() {
        return arriveMargin;
    }

    /** The episode this pet has opened. */
    void opened(UUID opened) {
        episode = opened;
    }

    /** @return the episode, while it is under way */
    Optional<Episode> episode(LiveHandle live) {
        return episode != null && live.pet().level() instanceof ServerLevel level
            ? Episodes.of(level).running(episode) : Optional.empty();
    }

    /**
     * @return what a step makes of being told the episode is over, {@code calledOff} if it was called off; or that it
     *         goes on, for any other news
     */
    StepStatus hear(Message message, String calledOff) {
        if (message instanceof Message.EpisodeOver over && over.episode().equals(episode)) {
            return over.completed() ? StepStatus.DONE : StepStatus.gaveUp(calledOff);
        }
        return StepStatus.RUNNING;
    }

    /** @return the stages of the episode, one step each, for as long as it is under way */
    public Routine.Part stages() {
        return new Routine.Part() {
            /** The stage the last step was for. */
            private int given = Integer.MIN_VALUE;

            @Override
            public Optional<Step> next(Handle handle) {
                Optional<Episode> running = episode(LiveHandle.of(handle)).filter(found -> found.stage() != given);
                running.ifPresent(found -> given = found.stage());
                return running.map(found -> new PlayStage(RoleRun.this, found.stage()));
            }
        };
    }

    /**
     * However the errand ends: an episode still under way is off, and the lead lets go of the idea it came for.
     *
     * @param handle the pet
     */
    public void end(Handle handle) {
        LiveHandle live = LiveHandle.of(handle);
        if (offer.leads()) {
            live.pet().getBrain().eraseMemory(InitMemory.ENCOUNTER.get());
        }
        if (live.pet().level() instanceof ServerLevel level) {
            episode(live).ifPresent(found -> found.leave(level, live.pet().getUUID()));
        }
    }
}
