package com.dwinovo.chiikawa.pack;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;

/**
 * The values of one kind that are in force, by file id. Replaced as a whole on every (re)load; a test or an in-game case
 * that wants other values replaces them the same way.
 *
 * @param <T> what a file holds
 */
public final class Slot<T> {
    private final List<Consumer<SortedMap<ResourceLocation, T>>> listeners = new CopyOnWriteArrayList<>();
    private volatile SortedMap<ResourceLocation, T> values = Collections.emptySortedMap();

    Slot() {
    }

    /** @return every value in force, by id */
    public SortedMap<ResourceLocation, T> all() {
        return values;
    }

    public Optional<T> get(ResourceLocation id) {
        return Optional.ofNullable(values.get(id));
    }

    /** @return the value of a kind that has one file, or nothing when it has none */
    public Optional<T> one() {
        SortedMap<ResourceLocation, T> current = values;
        return current.isEmpty() ? Optional.empty() : Optional.of(current.get(current.firstKey()));
    }

    /** Puts these in force in place of what there was, and tells whoever asked to be told. */
    public void replace(Map<ResourceLocation, T> replacement) {
        SortedMap<ResourceLocation, T> next = Collections.unmodifiableSortedMap(new TreeMap<>(replacement));
        values = next;
        listeners.forEach(listener -> listener.accept(next));
    }

    /** Has the listener told of every replacement from now on, so that what is worked out from the values is too. */
    public void onReplace(Consumer<SortedMap<ResourceLocation, T>> listener) {
        listeners.add(listener);
    }
}
