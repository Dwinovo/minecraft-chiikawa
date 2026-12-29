package com.dwinovo.chiikawa.entity.brain.errand.step;

import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Step;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepStatus;
import java.util.function.BooleanSupplier;

/**
 * A deed done where the pet stands, in the tick it takes: done if it could, and given up if not. So it is never cut
 * half way.
 */
public final class AtOnce implements Step {
    private final BooleanSupplier deed;

    /** @param deed does it, and says whether it could */
    public AtOnce(BooleanSupplier deed) {
        this.deed = deed;
    }

    @Override
    public void begin(Handle handle) {
    }

    @Override
    public StepStatus tick(Handle handle) {
        return deed.getAsBoolean() ? StepStatus.DONE : StepStatus.gaveUp("cannot");
    }
}
