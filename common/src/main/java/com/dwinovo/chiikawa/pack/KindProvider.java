package com.dwinovo.chiikawa.pack;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.server.packs.PackType;

/** Writes the default data of the kinds of one pack type. Shared by both loaders' data generators. */
final class KindProvider implements DataProvider {
    private final PackOutput output;
    private final PackType packType;
    private final List<DataKind<?>> kinds;

    KindProvider(PackOutput output, PackType packType, List<DataKind<?>> kinds) {
        this.output = output;
        this.packType = packType;
        this.kinds = kinds;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        PackOutput.Target target = packType == PackType.SERVER_DATA
            ? PackOutput.Target.DATA_PACK : PackOutput.Target.RESOURCE_PACK;
        return CompletableFuture.allOf(kinds.stream().flatMap(kind -> {
            PackOutput.PathProvider paths = output.createPathProvider(target, kind.directory());
            return kind.defaultFiles().entrySet().stream()
                .map(file -> DataProvider.saveStable(cache, file.getValue(), paths.json(file.getKey())));
        }).toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Chiikawa " + (packType == PackType.SERVER_DATA ? "Data Pack" : "Resource Pack") + " Kinds";
    }
}
