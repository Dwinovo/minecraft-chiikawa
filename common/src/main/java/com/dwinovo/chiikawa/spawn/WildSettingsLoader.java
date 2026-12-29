package com.dwinovo.chiikawa.spawn;

import com.dwinovo.chiikawa.Constants;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Server data reload listener for {@code data/chiikawa/pet_wild/wild.json}. A file that fails to parse is reported and
 * ignored, and with it no wild pet leaves.
 */
public final class WildSettingsLoader extends SimpleJsonResourceReloadListener<JsonElement> {
    public static final String DIRECTORY = "pet_wild";
    /** Id for loaders that register reload listeners by id. */
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, DIRECTORY);
    /** The one file the settings are in. */
    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "wild");

    private static final String LOG_PREFIX = "[chiikawa-wild] ";

    public WildSettingsLoader() {
        super(ExtraCodecs.JSON, FileToIdConverter.json(DIRECTORY));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Optional<WildSettings> settings = load(files);
        WildSettings.replace(settings);
        Constants.LOG.info(LOG_PREFIX + (settings.isPresent() ? "loaded the wild settings"
            : "no wild settings: wild pets never leave"));
    }

    /**
     * @param files parsed JSON by file id
     * @return the settings, or nothing when there is no such file or it does not decode
     */
    static Optional<WildSettings> load(Map<ResourceLocation, JsonElement> files) {
        JsonElement json = files.get(FILE);
        if (json == null) {
            return Optional.empty();
        }
        return WildSettings.CODEC.parse(JsonOps.INSTANCE, json)
            .ifError(error -> Constants.LOG.error(LOG_PREFIX + FILE + " is skipped, failed to parse: " + error.message()))
            .result();
    }
}
