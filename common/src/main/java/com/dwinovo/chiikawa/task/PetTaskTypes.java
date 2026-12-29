package com.dwinovo.chiikawa.task;

import com.dwinovo.chiikawa.data.PetTaskTypeData;
import com.dwinovo.chiikawa.init.InitRegistry;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.dwinovo.chiikawa.platform.Services;
import java.util.SortedMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;

/**
 * The task types currently loaded from data packs. Server-side only; replaced as a
 * whole on every data pack (re)load.
 */
public final class PetTaskTypes {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<PetTaskType> KIND = kind(capability -> Services.REGISTRY.containsKey(InitRegistry.PET_JOB_KEY, capability));

    private PetTaskTypes() {
    }

    /**
     * @param knownCapability whether a capability id is registered: a type naming one that is not is kept but warned
     *        about, since no pet could ever take or finish it
     */
    public static DataKind<PetTaskType> kind(Predicate<ResourceLocation> knownCapability) {
        return DataKind
            .serverData("task", "pet_task", FileFormat.of(PetTaskType.CODEC).noting((id, type, context) ->
                Stream.of(type.capability()).filter(knownCapability.negate())
                    .map(capability -> "is for unknown capability " + capability)))
            .defaults(PetTaskTypeData::all)
            .build();
    }

    /** @return every loaded type by id, in id order so a board's roll does not depend on load order */
    public static SortedMap<ResourceLocation, PetTaskType> all() {
        return KIND.slot().all();
    }
}
