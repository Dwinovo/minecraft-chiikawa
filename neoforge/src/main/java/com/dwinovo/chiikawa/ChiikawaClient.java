package com.dwinovo.chiikawa;

import com.dwinovo.chiikawa.menu.PetBackpackMenu;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.resources.Identifier;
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
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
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
import com.dwinovo.chiikawa.client.manual.GuiPropRenderer;
import com.dwinovo.chiikawa.client.music.ClientMusicStreamManager;
import com.dwinovo.chiikawa.client.photo.ClientPhotoCache;
import com.dwinovo.chiikawa.client.render.ExamDeskRenderer;
import com.dwinovo.chiikawa.client.render.LaborBoardRenderer;
import com.dwinovo.chiikawa.client.render.PropItemRenderer;
import com.dwinovo.chiikawa.client.render.PropBlockRenderer;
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
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> ClientMusicStreamManager.tick());
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut logout) -> ClientPhotoCache.clear());
        });
    }

    /** What is registered on this side only, each under the id of the thing it draws. */
    @SubscribeEvent
    static void registerClientRegistries(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, registry -> {
            // All 7 pets on the Bedrock pipeline. Mirrors the Fabric setup.
            renderer(registry, InitEntity.USAGI_PET.get(), UsagiRenderer::new);
            renderer(registry, InitEntity.HACHIWARE_PET.get(), HachiwareRenderer::new);
            renderer(registry, InitEntity.CHIIKAWA_PET.get(), ChiikawaRenderer::new);
            renderer(registry, InitEntity.SHISA_PET.get(), ShisaRenderer::new);
            renderer(registry, InitEntity.MOMONGA_PET.get(), MomongaRenderer::new);
            renderer(registry, InitEntity.KURIMANJU_PET.get(), KurimanjuRenderer::new);
            renderer(registry, InitEntity.RAKKO_PET.get(), RakkoRenderer::new);
            renderer(registry, InitEntity.FURUHONYA_PET.get(), FuruhonyaRenderer::new);
            renderer(registry, InitEntity.FLEETING_FRIEND.get(), FleetingFriendRenderer::new);
        });
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, registry -> {
            renderer(registry, InitBlockEntities.LABOR_BOARD.get(), context -> new LaborBoardRenderer());
            renderer(registry, InitBlockEntities.EXAM_DESK.get(), context -> new ExamDeskRenderer());
            renderer(registry, InitBlockEntities.SHOP.get(), context -> new PropBlockRenderer<>());
        });
        event.register(ClientRegistries.MENU_SCREEN, registry -> {
            MenuScreens.ScreenConstructor<PetBackpackMenu, PetBackpackScreen> screen = PetBackpackScreen::new;
            registry.register(BuiltInRegistries.MENU.getKey(InitMenu.PET_BACKPACK.get()), screen);
        });
        // Props are drawn from their own Bedrock models, as items as everywhere else.
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
            registry -> registry.register(PropItemRenderer.ID, PropItemRenderer.Unbaked.MAP_CODEC));
    }

    private static <T extends Entity> void renderer(RegisterEvent.RegisterHelper<EntityRendererProvider<?>> registry,
            EntityType<T> type, EntityRendererProvider<? super T> provider) {
        registry.register(BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

    private static <T extends BlockEntity, S extends BlockEntityRenderState> void renderer(
            RegisterEvent.RegisterHelper<BlockEntityRendererProvider<?, ?>> registry, BlockEntityType<T> type,
            BlockEntityRendererProvider<T, S> provider) {
        registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }

    @SubscribeEvent
    static void registerClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        NeoForgeModNetworking.registerClientPayloads(event);
    }

    @SubscribeEvent
    static void registerPictureInPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        // The handbook's props, pasted into its panels as the game pastes in a pet.
        event.register(GuiPropRenderer.State.class, GuiPropRenderer::new);
    }

    @SubscribeEvent
    static void registerReloadListeners(AddClientReloadListenersEvent event) {
        // Bakes the .geo.json / .animation.json into ModelLibrary + AnimationLibrary.
        // Without this the renderer's ModelLibrary.get(...) returns null and submit()
        // short-circuits — entity exists and is interactable but renders as nothing.
        event.addListener(
                Identifier.fromNamespaceAndPath(Chiikawa.MODID, "anim_loader"),
                new BedrockResourceLoader());
        event.addListener(DataKinds.CLIENT.id(), DataKinds.CLIENT.listener());
    }
}

