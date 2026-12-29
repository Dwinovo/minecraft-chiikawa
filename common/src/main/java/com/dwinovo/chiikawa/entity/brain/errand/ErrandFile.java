package com.dwinovo.chiikawa.entity.brain.errand;

import com.dwinovo.chiikawa.entity.brain.errand.work.Work;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkErrand;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkFile;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.dwinovo.chiikawa.pack.ReadContext;
import com.dwinovo.chiikawa.pack.Reading;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import net.minecraft.resources.ResourceLocation;

/**
 * What a {@code data/<namespace>/pet_errand/<errand>.json} holds. A file with an {@code "action"} is a work, see
 * {@link WorkFile}, and its errand exists only while the file does; any other file is the settings of the code errand it
 * is named for.
 *
 * @param work what the file says about the work, for a work file and no other
 * @param settings how the errand goes
 */
public record ErrandFile(Optional<Work<?, ?>> work, ErrandSettings<?> settings) {
    private static final Codec<ErrandFile> OF_A_WORK = WorkFile.CODEC.xmap(
        file -> new ErrandFile(Optional.of(file.work()), file.settings()),
        file -> WorkFile.of(file.work().orElseThrow(), file.settings()));

    /**
     * How a file is read and written. A work under the id of a code errand is refused, and a file that is neither a work
     * nor named for a code errand is meant for nothing there is.
     */
    public static final FileFormat<ErrandFile> FORMAT = FileFormat
        .<ErrandFile>chosen(
            (id, json) -> isWork(json) ? OF_A_WORK : ofACodeErrand(id),
            (id, file) -> file.work().isPresent() ? OF_A_WORK : ofACodeErrand(id))
        .gated((id, json) -> {
            if (isWork(json)) {
                return Errands.isCode(id)
                    ? Optional.of(Reading.refused("it is an errand written in code and cannot be a work"))
                    : Optional.empty();
            }
            return Errands.isCode(id) ? Optional.empty() : Optional.of(Reading.ignored("there is no such errand"));
        });

    /** @return whether this is work done to blocks the work sensor finds */
    public boolean doneToBlocks() {
        return work.flatMap(Work::blocks).isPresent();
    }

    /** @return the errand this file is about: the one its work makes, or else the code errand of this id */
    public ErrandType<?, ?> errand(ResourceLocation id) {
        return work.<ErrandType<?, ?>>map(found -> new WorkErrand<>(id, found)).orElseGet(() -> Errands.get(id));
    }

    /**
     * What one file says about the others can only be checked with all of them read, and what only the errand knows to
     * ask of its own, with the errand.
     */
    static Map<ResourceLocation, String> problems(SortedMap<ResourceLocation, ErrandFile> files, ReadContext context) {
        Map<ResourceLocation, ErrandSettings<?>> all = new HashMap<>();
        files.forEach((id, file) -> all.put(id, file.settings()));
        Map<ResourceLocation, String> problems = new HashMap<>();
        files.forEach((id, file) -> file.settings().problemAmong(id, all)
            .or(() -> file.settings().problemFor(file.errand(id)))
            .ifPresent(problem -> problems.put(id, problem)));
        return problems;
    }

    private static boolean isWork(JsonElement json) {
        return json instanceof JsonObject object && object.has("action");
    }

    private static Codec<ErrandFile> ofACodeErrand(ResourceLocation id) {
        return ErrandSettings.codecOf(id).xmap(settings -> new ErrandFile(Optional.empty(), settings), ErrandFile::settings);
    }
}
