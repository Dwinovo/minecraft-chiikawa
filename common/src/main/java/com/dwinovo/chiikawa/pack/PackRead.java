package com.dwinovo.chiikawa.pack;

import java.util.Map;
import org.slf4j.Logger;

/** Everything one reload read of one pack type, not yet in force. */
public final class PackRead {
    private final Map<DataKind<?>, KindRead<?>> reads;

    /** @param reads each kind's, in the order they were read */
    PackRead(Map<DataKind<?>, KindRead<?>> reads) {
        this.reads = reads;
    }

    /** @return what was read of that kind */
    @SuppressWarnings("unchecked")
    public <T> KindRead<T> of(DataKind<T> kind) {
        return (KindRead<T>) reads.get(kind);
    }

    /** Puts everything in force, each kind after those it comes after. */
    void install(Logger log) {
        reads.values().forEach(read -> read.install(log));
    }
}
