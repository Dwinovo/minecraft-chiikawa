package com.dwinovo.chiikawa.pack;

import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;

/** Reads the files of one kind: the shape picks them, the format reads each, the whole set is checked. */
final class KindReader {
    private KindReader() {
    }

    static <T> KindRead<T> read(DataKind<T> kind, Map<ResourceLocation, JsonElement> files, ReadContext context) {
        List<Message> messages = new ArrayList<>();
        SortedMap<ResourceLocation, T> values = new TreeMap<>();
        kind.shape().select(files, messages).forEach((id, json) -> {
            Reading<T> reading = kind.format().read(id, json, context);
            if (reading instanceof Reading.Accepted<T> accepted) {
                values.put(id, accepted.value());
                accepted.warnings().forEach(warning -> messages.add(Message.warning(id + " " + warning)));
            } else if (reading instanceof Reading.Refused<T> refused) {
                messages.add(Message.error(id + " is skipped, " + refused.why()));
            } else if (reading instanceof Reading.Ignored<T> ignored) {
                messages.add(Message.warning(id + " is skipped, " + ignored.why()));
            }
        });
        // Judged against every file that decoded, so that the order they are refused in makes no difference.
        new TreeMap<>(kind.check().problems(values, context)).forEach((id, problem) -> {
            values.remove(id);
            messages.add(Message.error(id + " is skipped, " + problem));
        });
        kind.shape().complete(values, messages);
        return new KindRead<>(kind, values, messages);
    }
}
