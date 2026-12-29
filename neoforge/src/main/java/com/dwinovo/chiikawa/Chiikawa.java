package com.dwinovo.chiikawa;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import com.dwinovo.chiikawa.command.ChiikawaDebugCommand;
import com.dwinovo.chiikawa.command.ChiikawaMusicCommand;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitBlocks;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.init.InitMenu;
import com.dwinovo.chiikawa.init.InitRegistry;
import com.dwinovo.chiikawa.init.InitSensor;
import com.dwinovo.chiikawa.init.InitCapabilities;
import com.dwinovo.chiikawa.init.InitSounds;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitLootConditions;
import com.dwinovo.chiikawa.init.InitTabs;
import com.dwinovo.chiikawa.init.InitDataComponents;
import com.dwinovo.chiikawa.init.InitEntityDataSerializers;
import com.dwinovo.chiikawa.entity.PetFollowKeeper;
import com.dwinovo.chiikawa.entity.PetRecall;
import com.dwinovo.chiikawa.entity.brain.personality.PetPersonalityLoader;
import com.dwinovo.chiikawa.qualification.QualificationLoader;
import com.dwinovo.chiikawa.shop.ShopCatalogLoader;
import com.dwinovo.chiikawa.social.PetInteractionLoader;
import com.dwinovo.chiikawa.spawn.PetSpawnLoader;
import com.dwinovo.chiikawa.spawn.WildSettingsLoader;
import com.dwinovo.chiikawa.spawn.WildSettingsLoader;
import com.dwinovo.chiikawa.spawn.PetSpawnsBiomeModifier;
import com.dwinovo.chiikawa.gametest.GameTestRegistration;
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
import com.dwinovo.chiikawa.platform.NeoForgeModNetworking;
import com.dwinovo.chiikawa.platform.NeoForgePlatformRegistryAccess;
import com.dwinovo.chiikawa.platform.Services;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Must match the mod id in META-INF/neoforge.mods.toml.
@Mod(Chiikawa.MODID)
public class Chiikawa {
    
    public static final String MODID = "chiikawa";

    public Chiikawa(IEventBus modEventBus) {

        NeoForgePlatformRegistryAccess.register(modEventBus);

        InitRegistry.init();
        InitMemory.init();
        InitSensor.init();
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
        InitCapabilities.init();
        FarmRegistry.init();
        Services.REGISTRY.registerToEventBus(modEventBus);
        Services.ENTITY.registerToEventBus(modEventBus);
        PetSpawnsBiomeModifier.register(modEventBus);
        GameTestRegistration.register(modEventBus);
        modEventBus.addListener(NeoForgeModNetworking::registerPayloads);
        NeoForge.EVENT_BUS.addListener(Chiikawa::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PetReviveRitualManager.tickServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> ServerMusicSystem.tickServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PetFollowKeeper.tickServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PetRecall.tickServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PhotoSystem.tickServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> ServerMusicSystem.stopServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> PhotoSystem.stopServer(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                SettingsServerPacketHandler.sync(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(Chiikawa::registerCommands);
        modEventBus.addListener(Chiikawa::buildCreativeTabContents);
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) -> {
            event.addListener(PetPersonalityLoader.ID, new PetPersonalityLoader());
            event.addListener(PetTaskTypeLoader.ID, new PetTaskTypeLoader());
            event.addListener(ShopCatalogLoader.ID, new ShopCatalogLoader());
            event.addListener(BoardLevelsLoader.ID, new BoardLevelsLoader());
            event.addListener(WhistleSettingsLoader.ID, new WhistleSettingsLoader());
            event.addListener(CameraSettingsLoader.ID, new CameraSettingsLoader());
            event.addListener(GiftingSettingsLoader.ID, new GiftingSettingsLoader());
            event.addListener(SurroundingsSettingsLoader.ID, new SurroundingsSettingsLoader());
            event.addListener(AnchorSettingsLoader.ID, new AnchorSettingsLoader());
            event.addListener(PetSpawnLoader.ID, new PetSpawnLoader());
            event.addListener(WildSettingsLoader.ID, new WildSettingsLoader());
            event.addListener(PetVoiceLoader.ID, new PetVoiceLoader());
            event.addListener(PetRemarkLoader.ID, new PetRemarkLoader());
            event.addListener(PetInteractionLoader.ID, new PetInteractionLoader());
            event.addListener(ErrandSettingsLoader.ID, new ErrandSettingsLoader());
            event.addListener(JobWorkLoader.ID, new JobWorkLoader());
            event.addListener(QualificationLoader.ID, new QualificationLoader(task -> PetTaskTypes.all().containsKey(task)));
        });

        InitCapabilities.register(modEventBus);

    }

    private static void buildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(InitTabs.MAIN_KEY)) {
            InitTabs.addMainItems(event::accept);
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof PetDollItem dollItem)) {
            return;
        }

        InteractionResult result = dollItem.tryStartCakeRitual(
            event.getLevel(),
            event.getEntity(),
            stack,
            event.getPos()
        );
        if (result != InteractionResult.PASS) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        ChiikawaMusicCommand.register(event.getDispatcher());
        ChiikawaDebugCommand.register(event.getDispatcher());
    }



}
