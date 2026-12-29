package com.dwinovo.chiikawa.data;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public class FabricDataGenerators implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
        for (String locale : LanguageData.LOCALES) {
            pack.addProvider((output, registries) -> new FabricModLanguageProvider(output, locale, registries));
        }
        pack.addProvider(FabricModItemModelProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<ModBlockModelProvider>) ModBlockModelProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PropItemModelProvider>) PropItemModelProvider::new);
        pack.addProvider(FabricModBlockTagsProvider::new);
        pack.addProvider(FabricModItemTagsProvider::new);
        pack.addProvider(FabricModEntityTagsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<FabricModSoundsProvider>) FabricModSoundsProvider::new);
        pack.addProvider(ModRecipeProvider.Runner::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PetPersonalityProvider>) PetPersonalityProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PetVoiceProvider>) PetVoiceProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PetRemarkProvider>) PetRemarkProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PetTaskTypeProvider>) PetTaskTypeProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<GameTestStructureProvider>) GameTestStructureProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<ShopCatalogProvider>) ShopCatalogProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<LaborBoardLevelProvider>) LaborBoardLevelProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<WhistleSettingsProvider>) WhistleSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<CameraSettingsProvider>) CameraSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<GiftingSettingsProvider>) GiftingSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<SurroundingsSettingsProvider>) SurroundingsSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<AnchorSettingsProvider>) AnchorSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PetSpawnProvider>) PetSpawnProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<WildSettingsProvider>) WildSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<PetInteractionProvider>) PetInteractionProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<ErrandSettingsProvider>) ErrandSettingsProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<JobWorkProvider>) JobWorkProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<QualificationProvider>) QualificationProvider::new);
        pack.addProvider((net.minecraft.data.DataProvider.Factory<ManualProvider>) ManualProvider::new);
        pack.addProvider((output, registries) -> new ModAdvancementProvider(output, registries));
        pack.addProvider((output, registries) -> new ModLootTableProvider(output, registries));
    }
}
