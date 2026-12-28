package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.keepsake.KeepsakeSettings;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** The generated way pets miss their keepsakes (0.1.6 design, section 4.10). */
public final class KeepsakeSettingsData {
    private KeepsakeSettingsData() {
    }

    public static Map<ResourceLocation, KeepsakeSettings> all() {
        // All the time for three days; after that a quarter of a minute of looking every eight minutes or so, the sensor
        // looking round once a second. It sees the thing as far off as a pet notices another.
        return Map.of(KeepsakeSettings.FILE, new KeepsakeSettings(3, 300, 0.002F, 16));
    }
}
