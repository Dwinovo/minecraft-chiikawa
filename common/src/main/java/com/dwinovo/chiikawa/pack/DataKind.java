package com.dwinovo.chiikawa.pack;

import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

/**
 * One kind of data a pack holds: where its files are, how one is read, what datagen writes and what is in force. A kind
 * is declared once, next to the class that answers questions about its values, and listed with the others in one place; reading,
 * storing and generating it are the same for every kind.
 *
 * @param <T> what a file holds
 */
public final class DataKind<T> {
    private final String name;
    private final PackType packType;
    private final String directory;
    private final FileFormat<T> format;
    private final Shape<T> shape;
    private final SetCheck<T> check;
    private final List<Supplier<? extends DataKind<?>>> dependencies;
    private final Supplier<Map<ResourceLocation, T>> defaults;
    private final Slot<T> slot = new Slot<>();

    private DataKind(Builder<T> builder) {
        this.name = builder.name;
        this.packType = builder.packType;
        this.directory = builder.directory;
        this.format = builder.format;
        this.shape = builder.shape;
        this.check = builder.check;
        this.dependencies = List.copyOf(builder.dependencies);
        this.defaults = Objects.requireNonNull(builder.defaults, () -> builder.name + " has no default data");
        // Before any reload a kind holds what it would with no files at all.
        SortedMap<ResourceLocation, T> initial = new TreeMap<>();
        shape.complete(initial, new ArrayList<>());
        slot.replace(initial);
    }

    /**
     * @param name what the kind is called in the log
     * @param directory where its files are, under {@code data/<namespace>/}
     * @param format how one file is read and written
     */
    public static <T> Builder<T> serverData(String name, String directory, FileFormat<T> format) {
        return new Builder<>(name, PackType.SERVER_DATA, directory, format);
    }

    /** As {@link #serverData}, for files under {@code assets/<namespace>/} that the client reads. */
    public static <T> Builder<T> clientResources(String name, String directory, FileFormat<T> format) {
        return new Builder<>(name, PackType.CLIENT_RESOURCES, directory, format);
    }

    /** @return how every line about this kind starts */
    public String logPrefix() {
        return "[chiikawa-" + name + "] ";
    }

    public PackType packType() {
        return packType;
    }

    public String directory() {
        return directory;
    }

    /** @return the values in force */
    public Slot<T> slot() {
        return slot;
    }

    /**
     * Reads these files without putting anything in force, for a kind that comes after no other.
     *
     * @param files parsed JSON by file id
     */
    public KindRead<T> read(Map<ResourceLocation, JsonElement> files) {
        return KindSet.of(packType, List.of(this)).read(Map.of(this, files)).of(this);
    }

    /** @return the default data as the files datagen writes, by file id */
    Map<ResourceLocation, JsonElement> defaultFiles() {
        Map<ResourceLocation, JsonElement> files = new TreeMap<>();
        defaults.get().forEach((id, value) -> files.put(id, format.write(id, value)));
        return files;
    }

    List<DataKind<?>> dependencies() {
        return dependencies.stream().<DataKind<?>>map(Supplier::get).toList();
    }

    FileFormat<T> format() {
        return format;
    }

    Shape<T> shape() {
        return shape;
    }

    SetCheck<T> check() {
        return check;
    }

    @Override
    public String toString() {
        return name;
    }

    /** What a kind says of itself where it differs from the others. */
    public static final class Builder<T> {
        private final String name;
        private final PackType packType;
        private final String directory;
        private final FileFormat<T> format;
        private final List<Supplier<? extends DataKind<?>>> dependencies = new ArrayList<>();
        private Shape<T> shape = Shape.everyFile();
        private SetCheck<T> check = (values, context) -> Map.of();
        private Supplier<Map<ResourceLocation, T>> defaults;

        private Builder(String name, PackType packType, String directory, FileFormat<T> format) {
            this.name = name;
            this.packType = packType;
            this.directory = directory;
            this.format = format;
        }

        /**
         * Only the file of this name is read. With none to use, the kind holds nothing.
         *
         * @param without what the game does then, said after "so "
         */
        public Builder<T> oneFile(ResourceLocation file, String without) {
            this.shape = Shape.oneFile(file, without, Optional.empty());
            return this;
        }

        /** As {@link #oneFile(ResourceLocation, String)}, holding the fallback when there is no file to use. */
        public Builder<T> oneFile(ResourceLocation file, String without, T fallback) {
            this.shape = Shape.oneFile(file, without, Optional.of(fallback));
            return this;
        }

        /** Checks all the files together once each has been read. */
        public Builder<T> check(SetCheck<T> check) {
            this.check = check;
            return this;
        }

        /** Has that kind read first, so that this one may look at it while being read. */
        public Builder<T> after(Supplier<? extends DataKind<?>> other) {
            this.dependencies.add(other);
            return this;
        }

        /** What datagen writes, by file id. */
        public Builder<T> defaults(Supplier<Map<ResourceLocation, T>> defaults) {
            this.defaults = defaults;
            return this;
        }

        public DataKind<T> build() {
            return new DataKind<>(this);
        }
    }
}
