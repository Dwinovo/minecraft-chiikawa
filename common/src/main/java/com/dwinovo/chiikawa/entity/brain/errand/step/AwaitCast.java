package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import com.dwinovo.chiikawa.episode.Episode;

/**
 * Waits for those the lead asked to say yes. Done when the episode begins its first stage, at once if nobody was asked;
 * gives up when it is turned down, and when no answer comes in time, which is a pet that is not listening. Always
 * interruptible.
 */
public final class AwaitCast implements Step {
    private final RoleRun run;
    private final int ticks;
    private long askedAt;

    /**
     * @param run the role
     * @param ticks how long to wait for the answers
     */
    public AwaitCast(RoleRun run, int ticks) {
        this.run = run;
        this.ticks = ticks;
    }

    @Override
    public void begin(Handle handle) {
        askedAt = handle.now();
    }

    @Override
    public StepStatus tick(Handle handle) {
        Episode episode = run.episode(LiveHandle.of(handle)).orElse(null);
        if (episode == null) {
            return StepStatus.gaveUp("declined");
        }
        if (episode.stage() != Episode.CASTING) {
            return StepStatus.DONE;
        }
        return handle.now() - askedAt >= ticks ? StepStatus.gaveUp("no_reply") : StepStatus.RUNNING;
    }

    @Override
    public StepStatus onMessage(Handle handle, Message message) {
        return run.hear(message, "declined");
    }
}
