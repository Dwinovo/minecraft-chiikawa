package com.dwinovo.chiikawa.happening;

import com.dwinovo.chiikawa.Constants;
import java.util.List;
import net.minecraft.server.level.ServerLevel;

/**
 * Tells everyone who listens what happened, one after another in the order they are given in. A listener that fails
 * is logged and the rest are told all the same: what one makes of a happening is no business of another's.
 */
public final class HappeningOutlet {
    private final List<Listener> listeners;

    public HappeningOutlet(List<Listener> listeners) {
        this.listeners = List.copyOf(listeners);
    }

    /** Tells every listener, now, on the server thread. */
    public void report(ServerLevel level, Happening happening) {
        for (Listener listener : listeners) {
            try {
                listener.heard(level, happening);
            } catch (RuntimeException ex) {
                Constants.LOG.error("[chiikawa-happening] a listener failed on {}", happening, ex);
            }
        }
    }

    /** Something that follows from what happens. */
    @FunctionalInterface
    public interface Listener {
        void heard(ServerLevel level, Happening happening);
    }
}
