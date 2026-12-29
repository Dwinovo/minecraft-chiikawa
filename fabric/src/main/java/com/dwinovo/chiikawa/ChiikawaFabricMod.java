package com.dwinovo.chiikawa;

import net.fabricmc.api.ModInitializer;
import com.dwinovo.chiikawa.command.ChiikawaDebugCommand;
import com.dwinovo.chiikawa.command.ChiikawaMusicCommand;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.init.InitRegistry;
import com.dwinovo.chiikawa.init.InitSensor;
import com.dwinovo.chiikawa.init.InitTag;
import com.dwinovo.chiikawa.init.InitSounds;
import com.dwinovo.chiikawa.init.InitMenu;
import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.init.InitEntityDataSerializers;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitBlocks;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitLootConditions;
import com.dwinovo.chiikawa.init.InitTabs;
import com.dwinovo.chiikawa.entity.PetFollowKeeper;
import com.dwinovo.chiikawa.entity.PetRecall;
import com.dwinovo.chiikawa.entity.brain.personality.PetPersonalityLoader;
import com.dwinovo.chiikawa.platform.FabricReloadListeners;
import com.dwinovo.chiikawa.qualification.QualificationLoader;
import com.dwinovo.chiikawa.shop.ShopCatalogLoader;
import com.dwinovo.chiikawa.social.PetInteractionLoader;
import com.dwinovo.chiikawa.spawn.FabricPetSpawns;
import com.dwinovo.chiikawa.spawn.PetSpawnLoader;
import com.dwinovo.chiikawa.spawn.WildSettingsLoader;
import com.dwinovo.chiikawa.task.BoardLevelsLoader;
import com.dwinovo.chiikawa.whistle.WhistleSettingsLoader;
import com.dwinovo.chiikawa.camera.CameraSettingsLoader;
import com.dwinovo.chiikawa.entity.brain.constraint.AnchorSettingsLoader;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandSettingsLoader;
import com.dwinovo.chiikawa.entity.brain.errand.remark.PetRemarkLoader;
import com.dwinovo.chiikawa.entity.job.JobWorkLoader;
import com.dwinovo.chiikawa.entity.brain.sensor.SurroundingsSettingsLoader;
import com.dwinovo.chiikawa.gifting.GiftingSettingsLoader;
import com.dwinovo.chiikawa.photo.PhotoSystem;
import com.dwinovo.chiikawa.task.PetTaskTypeLoader;
import com.dwinovo.chiikawa.task.PetTaskTypes;
import com.dwinovo.chiikawa.voice.PetVoiceLoader;
import com.dwinovo.chiikawa.entity.brain.task.farmer.crop.FarmRegistry;
import com.dwinovo.chiikawa.item.PetDollItem;
import com.dwinovo.chiikawa.item.PetReviveRitualManager;
import com.dwinovo.chiikawa.music.ServerMusicSystem;
import com.dwinovo.chiikawa.network.SettingsServerPacketHandler;
import com.dwinovo.chiikawa.platform.FabricModNetworking;
import com.dwinovo.chiikawa.platform.Services;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

public class ChiikawaFabricMod implements ModInitializer {
    @Override
    public void onInitialize() {
        InitRegistry.init();
        InitMemory.init();
        InitSensor.init();
        InitTag.init();
        InitLootConditions.init();
        InitSounds.init();
        InitMenu.init();
        InitDataComponents.init();
        InitEntityDataSerializers.init();
        InitEntity.init();
        InitBlocks.init();
        InitBlockEntities.init();
        InitItems.init();
        InitTabs.init();
        FarmRegistry.init();
        CreativeModeTabEvents.modifyOutputEvent(InitTabs.MAIN_KEY).register(output -> InitTabs.addMainItems(output::accept));
        FabricPetSpawns.init();
        Services.ENTITY.registerAttributes();
        Services.ENTITY.registerSpawnPlacements();
        FabricModNetworking.registerServer();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            ChiikawaMusicCommand.register(dispatcher);
            ChiikawaDebugCommand.register(dispatcher);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof PetDollItem dollItem)) {
                return InteractionResult.PASS;
            }
            return dollItem.tryStartCakeRitual(level, player, stack, hitResult.getBlockPos());
        });
        FabricReloadListeners.register(PackType.SERVER_DATA, PetPersonalityLoader.ID, new PetPersonalityLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, PetTaskTypeLoader.ID, new PetTaskTypeLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, ShopCatalogLoader.ID, new ShopCatalogLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, BoardLevelsLoader.ID, new BoardLevelsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, WhistleSettingsLoader.ID, new WhistleSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, CameraSettingsLoader.ID, new CameraSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, GiftingSettingsLoader.ID, new GiftingSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, SurroundingsSettingsLoader.ID, new SurroundingsSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, AnchorSettingsLoader.ID, new AnchorSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, PetSpawnLoader.ID, new PetSpawnLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, WildSettingsLoader.ID, new WildSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, PetVoiceLoader.ID, new PetVoiceLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, PetRemarkLoader.ID, new PetRemarkLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, PetInteractionLoader.ID, new PetInteractionLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, ErrandSettingsLoader.ID, new ErrandSettingsLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, JobWorkLoader.ID, new JobWorkLoader());
        FabricReloadListeners.register(PackType.SERVER_DATA, QualificationLoader.ID,
            new QualificationLoader(task -> PetTaskTypes.all().containsKey(task)));
        // A licence is checked against the slip types, which have to be loaded by then.
        FabricReloadListeners.runBefore(PackType.SERVER_DATA, PetTaskTypeLoader.ID, QualificationLoader.ID);
        ServerTickEvents.END_SERVER_TICK.register(PetReviveRitualManager::tickServer);
        ServerTickEvents.END_SERVER_TICK.register(ServerMusicSystem::tickServer);
        ServerTickEvents.END_SERVER_TICK.register(PetFollowKeeper::tickServer);
        ServerTickEvents.END_SERVER_TICK.register(PetRecall::tickServer);
        ServerTickEvents.END_SERVER_TICK.register(PhotoSystem::tickServer);
        ServerLifecycleEvents.SERVER_STOPPED.register(ServerMusicSystem::stopServer);
        ServerLifecycleEvents.SERVER_STOPPED.register(PhotoSystem::stopServer);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> SettingsServerPacketHandler.sync(handler.getPlayer()));
        Constants.LOG.info("Hello Chiikawa Fabric world!");
        CommonClass.init();
    }
}
