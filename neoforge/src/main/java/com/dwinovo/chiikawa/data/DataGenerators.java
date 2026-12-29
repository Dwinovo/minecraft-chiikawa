package com.dwinovo.chiikawa.data;

import java.util.concurrent.CompletableFuture;

import com.dwinovo.chiikawa.Chiikawa;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.util.Set;

@EventBusSubscriber(modid = Chiikawa.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class DataGenerators {
    private DataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        PackOutput output = event.getGenerator().getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        boolean client = event.includeClient();
        boolean server = event.includeServer();
        event.getGenerator().addProvider(client,
                new ModSoundDefinitionsProvider(output, existingFileHelper));
        event.getGenerator().addProvider(client,
                new ModItemModelProvider(output, existingFileHelper));
        event.getGenerator().addProvider(client, new ModBlockModelProvider(output));
        event.getGenerator().addProvider(client, new PropItemModelProvider(output));
        event.getGenerator().addProvider(client, new ManualProvider(output));
        for (String locale : LanguageData.LOCALES) {
            event.getGenerator().addProvider(client, new ModLanguageProvider(output, locale));
        }
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        event.getGenerator().addProvider(server,
                new DatapackBuiltinEntriesProvider(output, lookupProvider, ModDatapackRegistries.BUILDER,
                        Set.of(Chiikawa.MODID)));
        ModBlockTagsProvider blockTagsProvider = new ModBlockTagsProvider(output, lookupProvider, existingFileHelper);
        event.getGenerator().addProvider(server, blockTagsProvider);
        event.getGenerator().addProvider(server,
                new ModItemTagsProvider(output, lookupProvider, existingFileHelper));
        event.getGenerator().addProvider(server, new ModRecipeProvider(output, lookupProvider));
        event.getGenerator().addProvider(server, new PetPersonalityProvider(output));
        event.getGenerator().addProvider(server, new PetVoiceProvider(output));
        event.getGenerator().addProvider(server, new PetRemarkProvider(output));
        event.getGenerator().addProvider(server, new PetTaskTypeProvider(output));
        event.getGenerator().addProvider(server, new GameTestStructureProvider(output));
        event.getGenerator().addProvider(server, new ShopCatalogProvider(output));
        event.getGenerator().addProvider(server, new LaborBoardLevelProvider(output));
        event.getGenerator().addProvider(server, new WhistleSettingsProvider(output));
        event.getGenerator().addProvider(server, new CameraSettingsProvider(output));
        event.getGenerator().addProvider(server, new GiftingSettingsProvider(output));
        event.getGenerator().addProvider(server, new SurroundingsSettingsProvider(output));
        event.getGenerator().addProvider(server, new AnchorSettingsProvider(output));
        event.getGenerator().addProvider(server, new PetSpawnProvider(output));
        event.getGenerator().addProvider(server, new WildSettingsProvider(output));
        event.getGenerator().addProvider(server, new PetInteractionProvider(output));
        event.getGenerator().addProvider(server, new ErrandSettingsProvider(output));
        event.getGenerator().addProvider(server, new JobWorkProvider(output));
        event.getGenerator().addProvider(server, new QualificationProvider(output));
        event.getGenerator().addProvider(server, new ModAdvancementProvider(output, lookupProvider));
        event.getGenerator().addProvider(server, new ModLootTableProvider(output, lookupProvider));
        // Entity tags.
        event.getGenerator().addProvider(server,
            new ModEntityTagsProvider(
                output,
                lookupProvider,
                existingFileHelper
            )
        );
    }
}
