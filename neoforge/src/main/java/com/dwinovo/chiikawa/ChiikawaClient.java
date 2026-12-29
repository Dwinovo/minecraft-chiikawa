package com.dwinovo.chiikawa;

import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import com.dwinovo.chiikawa.client.anim.BedrockResourceLoader;
import com.dwinovo.chiikawa.client.anim.render.FleetingFriendRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.ChiikawaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.FuruhonyaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.HachiwareRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.KurimanjuRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.MomongaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.RakkoRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.ShisaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.UsagiRenderer;
import com.dwinovo.chiikawa.client.manual.ManualStageRenderState;
import com.dwinovo.chiikawa.client.manual.ManualStageRenderer;
import com.dwinovo.chiikawa.client.music.ClientMusicStreamManager;
import com.dwinovo.chiikawa.client.photo.ClientPhotoCache;
import com.dwinovo.chiikawa.client.render.ExamDeskRenderer;
import com.dwinovo.chiikawa.client.render.LaborBoardRenderer;
import com.dwinovo.chiikawa.client.render.PropBlockRenderer;
import com.dwinovo.chiikawa.client.render.PropItemRenderer;
import com.dwinovo.chiikawa.client.screen.PetBackpackScreen;
import com.dwinovo.chiikawa.client.screen.SettingsScreen;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitMenu;
import com.dwinovo.chiikawa.pack.DataKinds;
import com.dwinovo.chiikawa.platform.NeoForgeModNetworking;
import net.neoforged.neoforge.common.NeoForge;

// Client-only mod entry.
@Mod(value = Chiikawa.MODID, dist = Dist.CLIENT)
// Auto-register @SubscribeEvent methods.
@EventBusSubscriber(modid = Chiikawa.MODID, value = Dist.CLIENT)
public class ChiikawaClient {
    public ChiikawaClient(ModContainer container) {
        // The mod list's config button opens the settings screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SettingsScreen(parent));
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // All 7 pets on the Bedrock pipeline. Mirrors the Fabric setup.
            EntityRenderers.register(InitEntity.USAGI_PET.get(), UsagiRenderer::new);
            EntityRenderers.register(InitEntity.HACHIWARE_PET.get(), HachiwareRenderer::new);
            EntityRenderers.register(InitEntity.CHIIKAWA_PET.get(), ChiikawaRenderer::new);
            EntityRenderers.register(InitEntity.SHISA_PET.get(), ShisaRenderer::new);
            EntityRenderers.register(InitEntity.MOMONGA_PET.get(), MomongaRenderer::new);
            EntityRenderers.register(InitEntity.KURIMANJU_PET.get(), KurimanjuRenderer::new);
            EntityRenderers.register(InitEntity.RAKKO_PET.get(), RakkoRenderer::new);
            EntityRenderers.register(InitEntity.FURUHONYA_PET.get(), FuruhonyaRenderer::new);
            EntityRenderers.register(InitEntity.FLEETING_FRIEND.get(), FleetingFriendRenderer::new);
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> ClientMusicStreamManager.tick());
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut logout) -> ClientPhotoCache.clear());
        });
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(InitMenu.PET_BACKPACK.get(), PetBackpackScreen::new);
    }

    @SubscribeEvent
    static void registerClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        NeoForgeModNetworking.registerClientPayloads(event);
    }

    @SubscribeEvent
    static void registerSpecialModels(RegisterSpecialModelRendererEvent event) {
        // Props are drawn from their own Bedrock models, as items as everywhere else.
        event.register(PropItemRenderer.ID, PropItemRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent
    static void registerPictures(RegisterPictureInPictureRenderersEvent event) {
        // The handbook's pets and props, drawn into the picture each page hands the game.
        event.register(ManualStageRenderState.class, ManualStageRenderer::new);
    }

    @SubscribeEvent
    static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(InitBlockEntities.LABOR_BOARD.get(), context -> new LaborBoardRenderer());
        event.registerBlockEntityRenderer(InitBlockEntities.EXAM_DESK.get(), context -> new ExamDeskRenderer());
        event.registerBlockEntityRenderer(InitBlockEntities.SHOP.get(), context -> new PropBlockRenderer<>());
    }

    @SubscribeEvent
    static void registerReloadListeners(AddClientReloadListenersEvent event) {
        // Bakes the .geo.json / .animation.json into ModelLibrary + AnimationLibrary.
        // Without this the renderer's ModelLibrary.get(...) returns null and submit()
        // short-circuits — entity exists and is interactable but renders as nothing.
        event.addListener(
                ResourceLocation.fromNamespaceAndPath(Chiikawa.MODID, "anim_loader"),
                new BedrockResourceLoader());
        event.addListener(DataKinds.CLIENT.id(), DataKinds.CLIENT.listener());
    }
}

