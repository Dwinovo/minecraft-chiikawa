package com.dwinovo.chiikawa.pack;

import com.dwinovo.chiikawa.Constants;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

/** Collects every kind's files off the game thread, then reads them all and puts them in force. */
final class KindReloadListener
        extends SimplePreparableReloadListener<Map<DataKind<?>, Map<ResourceLocation, JsonElement>>> {
    private final KindSet kinds;

    KindReloadListener(KindSet kinds) {
        this.kinds = kinds;
    }

    @Override
    protected Map<DataKind<?>, Map<ResourceLocation, JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<DataKind<?>, Map<ResourceLocation, JsonElement>> files = new HashMap<>();
        for (DataKind<?> kind : kinds.kinds()) {
            Map<ResourceLocation, JsonElement> found = new HashMap<>();
            SimpleJsonResourceReloadListener.scanDirectory(manager, FileToIdConverter.json(kind.directory()),
                    JsonOps.INSTANCE, ExtraCodecs.JSON, found);
            files.put(kind, found);
        }
        return files;
    }

    @Override
    protected void apply(Map<DataKind<?>, Map<ResourceLocation, JsonElement>> files, ResourceManager manager,
            ProfilerFiller profiler) {
        kinds.read(files).install(Constants.LOG);
    }
}
