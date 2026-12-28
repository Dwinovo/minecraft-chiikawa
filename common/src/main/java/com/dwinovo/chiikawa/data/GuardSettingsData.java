package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.entity.GuardSettings;
import com.dwinovo.chiikawa.init.InitItems;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * The generated guards (0.1.6 design, section 4.9): a blue ribbon saves a pet once, and is a spent blue ribbon after.
 */
public final class GuardSettingsData {
    private GuardSettingsData() {
    }

    /** @return the guards by file id: the one file there is */
    public static Map<ResourceLocation, GuardSettings> all() {
        return Map.of(GuardSettings.FILE, new GuardSettings(List.of(new GuardSettings.Guard(
            id(InitItems.BLUE_RIBBON), Optional.of(id(InitItems.SPENT_BLUE_RIBBON))))));
    }

    private static ResourceLocation id(Supplier<Item> item) {
        return BuiltInRegistries.ITEM.getKey(item.get());
    }
}
