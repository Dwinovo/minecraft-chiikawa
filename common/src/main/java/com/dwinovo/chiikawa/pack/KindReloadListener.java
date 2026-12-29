package com.dwinovo.chiikawa.pack;

import com.dwinovo.chiikawa.Constants;
import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

/** Collects every kind's files off the game thread, then reads them all and puts them in force. */
final class KindReloadListener
        extends SimplePreparableReloadListener<Map<DataKind<?>, Map<Identifier, JsonElement>>> {
    private final KindSet kinds;

    KindReloadListener(KindSet kinds) {
        this.kinds = kinds;
    }

    @Override
    protected Map<DataKind<?>, Map<Identifier, JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<DataKind<?>, Map<Identifier, JsonElement>> files = new HashMap<>();
        for (DataKind<?> kind : kinds.kinds()) {
            files.put(kind, new DirectoryFiles(kind.directory()).prepare(manager, profiler));
        }
        return files;
    }

    @Override
    protected void apply(Map<DataKind<?>, Map<Identifier, JsonElement>> files, ResourceManager manager,
            ProfilerFiller profiler) {
        kinds.read(files).install(Constants.LOG);
    }

    /** Vanilla's JSON listener, asked only for the files of one directory: what it gathers is what it prepares. */
    private static final class DirectoryFiles extends SimpleJsonResourceReloadListener<JsonElement> {
        DirectoryFiles(String directory) {
            super(ExtraCodecs.JSON, FileToIdConverter.json(directory));
        }

        @Override
        public Map<Identifier, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
            return super.prepare(manager, profiler);
        }

        @Override
        protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        }
    }
}
