package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.spawn.WildSettings;
import com.dwinovo.chiikawa.spawn.WildSettingsLoader;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * The generated wild settings (0.1.6 design, section 2): a wild pet nobody has tamed lingers as long as a stray cat of
 * the game's does before it may leave.
 */
public final class WildSettingsData {
    /** Two minutes. */
    private static final int LINGER = 2400;

    private WildSettingsData() {
    }

    /** @return the settings by file id: the one file there is */
    public static Map<ResourceLocation, WildSettings> all() {
        return Map.of(WildSettingsLoader.FILE, new WildSettings(LINGER));
    }
}
