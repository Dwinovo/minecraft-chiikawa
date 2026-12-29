package com.dwinovo.chiikawa.pack;

import com.google.gson.JsonElement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;

/**
 * Which files of its directory a kind reads, and what it has when they are not there.
 *
 * @param <T> what a file holds
 */
interface Shape<T> {
    /** @return those of the files that are read, in order of id; a warning for each of the others */
    SortedMap<ResourceLocation, JsonElement> select(Map<ResourceLocation, JsonElement> files, List<Message> messages);

    /** Says what is missing from the values that were read, and fills in what stands for it. */
    void complete(SortedMap<ResourceLocation, T> values, List<Message> messages);

    /** Every file, one value each. */
    static <T> Shape<T> everyFile() {
        return new Shape<>() {
            @Override
            public SortedMap<ResourceLocation, JsonElement> select(Map<ResourceLocation, JsonElement> files,
                    List<Message> messages) {
                return new TreeMap<>(files);
            }

            @Override
            public void complete(SortedMap<ResourceLocation, T> values, List<Message> messages) {
            }
        };
    }

    /**
     * One file of a given name.
     *
     * @param file the file that is read
     * @param without what the game does without it, said after "so "
     * @param fallback what stands for it when there is none to use, if anything does
     */
    static <T> Shape<T> oneFile(ResourceLocation file, String without, Optional<T> fallback) {
        return new Shape<>() {
            @Override
            public SortedMap<ResourceLocation, JsonElement> select(Map<ResourceLocation, JsonElement> files,
                    List<Message> messages) {
                SortedMap<ResourceLocation, JsonElement> selected = new TreeMap<>();
                new TreeMap<>(files).forEach((id, json) -> {
                    if (id.equals(file)) {
                        selected.put(id, json);
                    } else {
                        messages.add(Message.warning(id + " is skipped, only " + file + " is read"));
                    }
                });
                return selected;
            }

            @Override
            public void complete(SortedMap<ResourceLocation, T> values, List<Message> messages) {
                if (!values.containsKey(file)) {
                    messages.add(Message.error("no " + file + " could be read, so " + without));
                    fallback.ifPresent(value -> values.put(file, value));
                }
            }
        };
    }
}
