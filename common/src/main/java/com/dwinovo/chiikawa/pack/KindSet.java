package com.dwinovo.chiikawa.pack;

import com.dwinovo.chiikawa.Constants;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.stream.Stream;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * The kinds of one pack type, in the order they can be read in: each after those it comes after. A loader registers its
 * one {@link #listener}, a data generator its one {@link #provider}.
 */
public final class KindSet {
    private final PackType packType;
    private final List<DataKind<?>> kinds;

    private KindSet(PackType packType, List<DataKind<?>> kinds) {
        this.packType = packType;
        this.kinds = kinds;
    }

    /**
     * @param packType which of the kinds to take
     * @param all every kind there is
     * @throws IllegalStateException if kinds come after each other in a circle, or after one that is not among them
     */
    public static KindSet of(PackType packType, List<DataKind<?>> all) {
        List<DataKind<?>> wanted = all.stream().filter(kind -> kind.packType() == packType).toList();
        Set<DataKind<?>> ordered = new LinkedHashSet<>();
        wanted.forEach(kind -> place(kind, wanted, new LinkedHashSet<>(), ordered));
        return new KindSet(packType, List.copyOf(ordered));
    }

    private static void place(DataKind<?> kind, List<DataKind<?>> wanted, Set<DataKind<?>> waiting, Set<DataKind<?>> ordered) {
        if (ordered.contains(kind)) {
            return;
        }
        if (!waiting.add(kind)) {
            throw new IllegalStateException("Kinds of data come after each other in a circle: "
                + String.join(" -> ", Stream.concat(waiting.stream(), Stream.of(kind)).map(DataKind::toString).toList()));
        }
        for (DataKind<?> other : kind.dependencies()) {
            if (!wanted.contains(other)) {
                throw new IllegalStateException(kind + " comes after " + other + ", which is not read along with it");
            }
            place(other, wanted, waiting, ordered);
        }
        waiting.remove(kind);
        ordered.add(kind);
    }

    /** @return what the listener is registered as, where a loader wants a name */
    public ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID,
            packType == PackType.SERVER_DATA ? "server_data" : "client_resources");
    }

    /** @return the one listener that reads all of these on a (re)load */
    public PreparableReloadListener listener() {
        return new KindReloadListener(this);
    }

    /** @return the one data provider that writes the default data of all of these */
    public DataProvider provider(PackOutput output) {
        return new KindProvider(output, packType, kinds);
    }

    List<DataKind<?>> kinds() {
        return kinds;
    }

    /**
     * Reads every kind, without putting anything in force.
     *
     * @param files parsed JSON by file id, for each kind that has any
     */
    public PackRead read(Map<DataKind<?>, Map<ResourceLocation, JsonElement>> files) {
        Map<DataKind<?>, KindRead<?>> reads = new LinkedHashMap<>();
        for (DataKind<?> kind : kinds) {
            reads.put(kind, KindReader.read(kind, files.getOrDefault(kind, Map.of()), context(kind, files, reads)));
        }
        return new PackRead(reads);
    }

    private static ReadContext context(DataKind<?> reader, Map<DataKind<?>, Map<ResourceLocation, JsonElement>> files,
            Map<DataKind<?>, KindRead<?>> reads) {
        List<DataKind<?>> allowed = new ArrayList<>(reader.dependencies());
        return new ReadContext() {
            @Override
            @SuppressWarnings("unchecked")
            public <U> SortedMap<ResourceLocation, U> valuesOf(DataKind<U> kind) {
                check(kind);
                return (SortedMap<ResourceLocation, U>) reads.get(kind).values();
            }

            @Override
            public Map<ResourceLocation, JsonElement> filesOf(DataKind<?> kind) {
                check(kind);
                return files.getOrDefault(kind, Map.of());
            }

            private void check(DataKind<?> kind) {
                if (!allowed.contains(kind)) {
                    throw new IllegalStateException(reader + " looks at " + kind + " without saying it comes after it");
                }
            }
        };
    }
}
