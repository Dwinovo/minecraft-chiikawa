package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.pack.DataKinds;
import java.util.concurrent.CompletableFuture;

import com.dwinovo.chiikawa.Chiikawa;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@EventBusSubscriber(modid = Chiikawa.MODID)
public final class DataGenerators {
    private DataGenerators() {
    }

    /** The biome modifier, the recipes, the advancement and the loot tables: all registry entries, written with the rest of them. */
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.gatherFor(Chiikawa.MODID)
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ModBiomeModifiers::bootstrap)
            .add(ModRecipeProvider.bootstrap())
            .advancement(ModAdvancementProvider::new)
            .add(Registries.LOOT_TABLE, new ModLootTableProvider());
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.addProvider(ModSoundDefinitionsProvider::new);
        event.addProvider(ModItemModelProvider::new);
        event.addProvider(PropAtlasProvider::new);
        event.addProvider(DataKinds.CLIENT::provider);
        for (String locale : LanguageData.LOCALES) {
            event.addProvider(output -> new ModLanguageProvider(output, locale));
        }
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.registries();

        event.addProvider(output -> new ModBlockTagsProvider(output, lookupProvider));
        event.addProvider(output -> new ModItemTagsProvider(output, lookupProvider));
        event.addProvider(DataKinds.SERVER::provider);
        event.addProvider(GameTestStructureProvider::new);
        // Entity tags.
        event.addProvider(output -> new ModEntityTagsProvider(output, lookupProvider));
    }
}
