package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.init.InitItems;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

public class ForgeModItemModelProvider extends ItemModelProvider {

    public ForgeModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Constants.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        generateSpawnEggs();
        generateDolls();
        generatedItem(InitItems.MUSIC_BOX.get());
        generatedItem(InitItems.SIMPLE_DISH.get());
        generatedItem(InitItems.WEEDING_BOOK.get());
        generatedItem(InitItems.WHISTLE_CANDY.get());
        generatedItem(InitItems.PET_BELL.get());
        generatedItem(InitItems.FILM.get());
        generatedItem(InitItems.RIBBON_COOKIE.get());
        generatedItem(InitItems.ICE_POP.get());
        generatedItem(InitItems.BLUE_RIBBON.get());
        // The same ribbon, without the glint: one sprite for both.
        getBuilder("spent_blue_ribbon")
            .parent(new net.minecraftforge.client.model.generators.ModelFile.UncheckedModelFile("item/generated"))
            .texture("layer0", new ResourceLocation(Constants.MOD_ID, "item/blue_ribbon"));
        // The props' item models, the weapons' among them, come from PropItemModelProvider, shared with Fabric.
    }

    private void generateSpawnEggs() {
        generatedItem(InitItems.USAGI_SPAWN_EGG.get());
        generatedItem(InitItems.HACHIWARE_SPAWN_EGG.get());
        generatedItem(InitItems.CHIIKAWA_SPAWN_EGG.get());
        generatedItem(InitItems.SHISA_SPAWN_EGG.get());
        generatedItem(InitItems.MOMONGA_SPAWN_EGG.get());
        generatedItem(InitItems.KURIMANJU_SPAWN_EGG.get());
        generatedItem(InitItems.RAKKO_SPAWN_EGG.get());
        generatedItem(InitItems.FURUHONYA_SPAWN_EGG.get());
    }

    private void generateDolls() {
        generatedItem(InitItems.USAGI_DOLL.get());
        generatedItem(InitItems.HACHIWARE_DOLL.get());
        generatedItem(InitItems.CHIIKAWA_DOLL.get());
        generatedItem(InitItems.SHISA_DOLL.get());
        generatedItem(InitItems.MOMONGA_DOLL.get());
        generatedItem(InitItems.KURIMANJU_DOLL.get());
        generatedItem(InitItems.RAKKO_DOLL.get());
        generatedItem(InitItems.FURUHONYA_DOLL.get());
    }

    private void generatedItem(net.minecraft.world.item.Item item) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        getBuilder(id.getPath())
            .parent(new net.minecraftforge.client.model.generators.ModelFile.UncheckedModelFile("item/generated"))
            .texture("layer0", new ResourceLocation(id.getNamespace(), "item/" + id.getPath()));
    }
}
