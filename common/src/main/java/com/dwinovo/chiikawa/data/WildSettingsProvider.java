package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.spawn.WildSettings;
import com.dwinovo.chiikawa.spawn.WildSettingsLoader;
import com.mojang.serialization.JsonOps;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/**
 * Writes {@link WildSettingsData} to {@code data/chiikawa/pet_wild/wild.json}.
 * Shared by both loaders' data generators.
 */
public final class WildSettingsProvider implements DataProvider {
    private final PackOutput.PathProvider pathProvider;

    public WildSettingsProvider(PackOutput output) {
        this.pathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, WildSettingsLoader.DIRECTORY);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(WildSettingsData.all().entrySet().stream()
            .map(entry -> DataProvider.saveStable(cache,
                WildSettings.CODEC.encodeStart(JsonOps.INSTANCE, entry.getValue()).getOrThrow(false, Constants.LOG::error),
                pathProvider.json(entry.getKey())))
            .toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Chiikawa Wild Settings";
    }
}
