package com.dwinovo.chiikawa.pack;

import java.util.Map;
import java.util.SortedMap;
import net.minecraft.resources.ResourceLocation;

/**
 * What can only be told of a file with all the others of its kind read.
 *
 * @param <T> what a file holds
 */
@FunctionalInterface
public interface SetCheck<T> {
    /**
     * @param values every file that was read, by id
     * @return what is wrong with each file that is to be refused, said after "is skipped, "
     */
    Map<ResourceLocation, String> problems(SortedMap<ResourceLocation, T> values, ReadContext context);
}
