package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import com.dwinovo.chiikawa.voice.VoiceMoment;

/**
 * Stands a moment, at a loss: now and then it scratches its head over it, and says what a pet says in trouble, if its
 * character says anything. Always interruptible.
 */
public final class ScratchHead implements Step {
    private final float chance;
    private final int ticks;
    private long until;

    /**
     * @param chance the chance that it scratches its head
     * @param ticks how long it stands there
     */
    public ScratchHead(float chance, int ticks) {
        this.chance = chance;
        this.ticks = ticks;
    }

    @Override
    public void begin(Handle handle) {
        until = handle.now() + ticks;
        handle.stopWalking();
        if (LiveHandle.of(handle).pet().getRandom().nextFloat() < chance) {
            handle.reaction(PetReaction.CONFUSED);
            handle.say(VoiceMoment.TROUBLE);
        }
    }

    @Override
    public StepStatus tick(Handle handle) {
        return handle.now() >= until ? StepStatus.DONE : StepStatus.RUNNING;
    }
}
