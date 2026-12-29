package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.init.InitItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public final class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Constants.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        basicItem(InitItems.USAGI_SPAWN_EGG.get());
        basicItem(InitItems.HACHIWARE_SPAWN_EGG.get());
        basicItem(InitItems.CHIIKAWA_SPAWN_EGG.get());
        basicItem(InitItems.SHISA_SPAWN_EGG.get());
        basicItem(InitItems.MOMONGA_SPAWN_EGG.get());
        basicItem(InitItems.KURIMANJU_SPAWN_EGG.get());
        basicItem(InitItems.RAKKO_SPAWN_EGG.get());
        basicItem(InitItems.FURUHONYA_SPAWN_EGG.get());

        basicItem(InitItems.USAGI_DOLL.get());
        basicItem(InitItems.HACHIWARE_DOLL.get());
        basicItem(InitItems.CHIIKAWA_DOLL.get());
        basicItem(InitItems.SHISA_DOLL.get());
        basicItem(InitItems.MOMONGA_DOLL.get());
        basicItem(InitItems.KURIMANJU_DOLL.get());
        basicItem(InitItems.RAKKO_DOLL.get());
        basicItem(InitItems.FURUHONYA_DOLL.get());

        basicItem(InitItems.MUSIC_BOX.get());
        basicItem(InitItems.SIMPLE_DISH.get());
        basicItem(InitItems.WEEDING_BOOK.get());
        basicItem(InitItems.PET_BELL.get());
        basicItem(InitItems.WHISTLE_CANDY.get());
        basicItem(InitItems.FILM.get());
        basicItem(InitItems.RIBBON_COOKIE.get());
        basicItem(InitItems.ICE_POP.get());
        basicItem(InitItems.BLUE_RIBBON.get());
        // The same ribbon, without the glint: one sprite for both.
        withExistingParent("spent_blue_ribbon", "item/generated")
            .texture("layer0", modLoc("item/blue_ribbon"));
        // The props' item models, the weapons' among them, come from PropItemModelProvider, shared with Fabric.
    }
}
