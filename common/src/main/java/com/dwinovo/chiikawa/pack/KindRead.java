package com.dwinovo.chiikawa.pack;

import java.util.Collections;
import java.util.List;
import java.util.SortedMap;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * One kind as a reload read it, not yet in force.
 *
 * @param <T> what a file holds
 */
public final class KindRead<T> {
    private final DataKind<T> kind;
    private final SortedMap<ResourceLocation, T> values;
    private final List<Message> messages;

    KindRead(DataKind<T> kind, SortedMap<ResourceLocation, T> values, List<Message> messages) {
        this.kind = kind;
        this.values = Collections.unmodifiableSortedMap(values);
        this.messages = List.copyOf(messages);
    }

    /** @return the values that are used, by file id */
    public SortedMap<ResourceLocation, T> values() {
        return values;
    }

    /** @return what is broken or missing */
    public List<String> errors() {
        return lines(true);
    }

    /** @return what is only suspicious */
    public List<String> warnings() {
        return lines(false);
    }

    private List<String> lines(boolean broken) {
        return messages.stream().filter(message -> message.broken() == broken)
            .map(message -> kind.logPrefix() + message.text()).toList();
    }

    /** Puts the values in force and writes down what there is to say. */
    void install(Logger log) {
        errors().forEach(log::error);
        warnings().forEach(log::warn);
        kind.slot().replace(values);
        log.info("{}loaded {} from {}", kind.logPrefix(), values.size(), kind.directory());
    }
}
