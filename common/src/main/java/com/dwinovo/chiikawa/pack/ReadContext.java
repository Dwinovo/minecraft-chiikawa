package com.dwinovo.chiikawa.pack;

import com.google.gson.JsonElement;
import java.util.Map;
import java.util.SortedMap;
import net.minecraft.resources.ResourceLocation;

/**
 * What a kind may look at while its own files are read: the other kinds it says it comes after, as this same reload has
 * them, not as the last one left them. Asking for any other kind is a mistake in the declaration and throws.
 */
public interface ReadContext {
    /** @return what was read of that kind, by file id: only the files that are used */
    <U> SortedMap<ResourceLocation, U> valuesOf(DataKind<U> kind);

    /** @return every file the packs have of that kind, by file id, used or not */
    Map<ResourceLocation, JsonElement> filesOf(DataKind<?> kind);
}
