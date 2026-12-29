package com.dwinovo.chiikawa.init;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.platform.Services;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class InitTabs {
    public static final ResourceLocation MAIN_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "main");
    public static final ResourceKey<CreativeModeTab> MAIN_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, MAIN_ID);

    public static final Supplier<CreativeModeTab> MAIN =
        Services.REGISTRY.<CreativeModeTab>register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            MAIN_ID,
            () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                .title(Component.translatable("itemGroup.chiikawa"))
                .icon(() -> new ItemStack(InitItems.USAGI_SPAWN_EGG.get()))
                .displayItems((parameters, output) -> addMainItems(output::accept))
                .build()
        );

    /** Everything the mod adds, the handbook first: it is where a newcomer starts. */
    private static final List<Supplier<? extends ItemLike>> MAIN_ITEMS = List.of(
        InitItems.HANDBOOK,
        InitItems.USAGI_SPAWN_EGG,
        InitItems.HACHIWARE_SPAWN_EGG,
        InitItems.CHIIKAWA_SPAWN_EGG,
        InitItems.SHISA_SPAWN_EGG,
        InitItems.MOMONGA_SPAWN_EGG,
        InitItems.KURIMANJU_SPAWN_EGG,
        InitItems.RAKKO_SPAWN_EGG,
        InitItems.FURUHONYA_SPAWN_EGG,
        InitItems.USAGI_DOLL,
        InitItems.HACHIWARE_DOLL,
        InitItems.CHIIKAWA_DOLL,
        InitItems.SHISA_DOLL,
        InitItems.MOMONGA_DOLL,
        InitItems.KURIMANJU_DOLL,
        InitItems.RAKKO_DOLL,
        InitItems.FURUHONYA_DOLL,
        InitItems.USAGI_WEAPON,
        InitItems.HACHIWARE_WEAPON,
        InitItems.CHIIKAWA_WEAPON,
        InitItems.RAKKO_SWORD,
        InitItems.MUSIC_BOX,
        InitItems.LABOR_BOARD,
        InitItems.SHOP,
        InitItems.EXAM_DESK,
        InitItems.BACKPACK,
        InitItems.BEAR_POUCH,
        InitItems.WHALE_POUCH,
        InitItems.STAR_POUCH,
        InitItems.SIMPLE_DISH,
        InitItems.WEEDING_BOOK,
        InitItems.PET_BELL,
        InitItems.WHISTLE_CANDY,
        InitItems.CAMERA,
        InitItems.FILM,
        InitItems.RIBBON_COOKIE,
        InitItems.ICE_POP,
        InitItems.BLUE_RIBBON,
        InitItems.SPENT_BLUE_RIBBON
    );

    private InitTabs() {
    }

    public static void init() {
    }

    public static void addMainItems(Consumer<ItemLike> output) {
        MAIN_ITEMS.forEach(item -> output.accept(item.get()));
    }
}
