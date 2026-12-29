package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Chiikawa;
import com.dwinovo.chiikawa.init.InitItems;

import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModItemModelProvider extends ModelProvider {
    public ModItemModelProvider(PackOutput output) {
        super(output, Chiikawa.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        generateSpawnEggs(itemModels);
        generateDolls(itemModels);

        itemModels.generateFlatItem(InitItems.MUSIC_BOX.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.SIMPLE_DISH.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.WEEDING_BOOK.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.PET_BELL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.WHISTLE_CANDY.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.FILM.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.RIBBON_COOKIE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.ICE_POP.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.BLUE_RIBBON.get(), ModelTemplates.FLAT_ITEM);
        // The same ribbon, without the glint: one sprite for both.
        itemModels.generateFlatItem(InitItems.SPENT_BLUE_RIBBON.get(), InitItems.BLUE_RIBBON.get(), ModelTemplates.FLAT_ITEM);
        // The props' item models, the weapons' among them, come from PropItemModelProvider, shared with Fabric.
    }

    /** The blocks' states and models come from ModBlockModelProvider, shared with Fabric. */
    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.empty();
    }

    /** Every item but the props, whose models this provider leaves to PropItemModelProvider. */
    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        Set<Item> props = InitItems.PROPS.stream().map(Supplier::get).collect(Collectors.toSet());
        return super.getKnownItems().filter(item -> !props.contains(item.value()));
    }

    private static void generateSpawnEggs(ItemModelGenerators itemModels) {
        itemModels.generateFlatItem(InitItems.USAGI_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.HACHIWARE_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.CHIIKAWA_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.SHISA_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.MOMONGA_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.KURIMANJU_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.RAKKO_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.FURUHONYA_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
    }

    private static void generateDolls(ItemModelGenerators itemModels) {
        itemModels.generateFlatItem(InitItems.USAGI_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.HACHIWARE_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.CHIIKAWA_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.SHISA_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.MOMONGA_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.KURIMANJU_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.RAKKO_DOLL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(InitItems.FURUHONYA_DOLL.get(), ModelTemplates.FLAT_ITEM);
    }
}
