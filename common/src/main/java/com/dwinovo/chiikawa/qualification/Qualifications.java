package com.dwinovo.chiikawa.qualification;

import com.dwinovo.chiikawa.data.QualificationData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.dwinovo.chiikawa.task.PetTaskType;
import com.dwinovo.chiikawa.task.PetTaskTypes;
import java.util.Optional;
import java.util.SortedMap;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;

/**
 * The licences currently loaded from data packs. Server-side only; replaced as a whole on
 * every data pack (re)load.
 */
public final class Qualifications {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<Qualification> KIND = kind(PetTaskTypes.KIND);

    private Qualifications() {
    }

    /**
     * @param tasks the slip types licences are practised on: a licence whose practice is a slip type no data pack has is
     *        kept but warned about, since no pet could ever practise for it
     */
    public static DataKind<Qualification> kind(DataKind<PetTaskType> tasks) {
        return DataKind
            .serverData("licence", "pet_qualification", FileFormat.of(Qualification.CODEC).noting((id, qualification, context) ->
                Stream.of(qualification.practiceTask()).filter(task -> !context.valuesOf(tasks).containsKey(task))
                    .map(task -> "is practised by unknown slip type " + task)))
            .after(() -> tasks)
            .defaults(QualificationData::all)
            .build();
    }

    /** @return every loaded licence by id, in id order */
    public static SortedMap<ResourceLocation, Qualification> all() {
        return KIND.slot().all();
    }

    /** @return the licence with this id, if a data pack has it */
    public static Optional<Qualification> get(ResourceLocation id) {
        return KIND.slot().get(id);
    }
}
