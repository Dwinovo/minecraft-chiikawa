package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.entity.brain.errand.ErrandFile;
import com.dwinovo.chiikawa.entity.brain.errand.work.Work;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;

/**
 * The generated {@code pet_errand} files: the settings of every errand, and beside the settings of a work its
 * definition, see {@link WorkData}. The one place they are put together, so that what is written and what a test loads
 * cannot differ.
 */
public final class ErrandFiles {
    private ErrandFiles() {
    }

    /** @return each errand's file, by the id of the errand */
    public static Map<ResourceLocation, ErrandFile> all() {
        Map<ResourceLocation, Work<?, ?>> works = WorkData.all();
        Map<ResourceLocation, ErrandFile> files = new TreeMap<>();
        ErrandSettingsData.all().forEach((id, settings) ->
            files.put(id, new ErrandFile(Optional.ofNullable(works.get(id)), settings)));
        works.keySet().forEach(id -> {
            if (!files.containsKey(id)) {
                throw new IllegalStateException(id + " is a work and has no settings");
            }
        });
        return files;
    }
}
