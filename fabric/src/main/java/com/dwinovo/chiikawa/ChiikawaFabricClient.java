package com.dwinovo.chiikawa;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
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
import com.dwinovo.chiikawa.client.render.PropBlockRenderer;
import com.dwinovo.chiikawa.client.render.PropItemRenderer;
import com.dwinovo.chiikawa.client.screen.PetBackpackScreen;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitMenu;
import com.dwinovo.chiikawa.pack.DataKinds;
import com.dwinovo.chiikawa.platform.FabricModNetworking;
import com.dwinovo.chiikawa.platform.FabricReloadListeners;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public class ChiikawaFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // All 7 pets on the Bedrock pipeline.
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.USAGI_PET.get(), UsagiRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.HACHIWARE_PET.get(), HachiwareRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.CHIIKAWA_PET.get(), ChiikawaRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.SHISA_PET.get(), ShisaRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.MOMONGA_PET.get(), MomongaRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.KURIMANJU_PET.get(), KurimanjuRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.RAKKO_PET.get(), RakkoRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.FURUHONYA_PET.get(), FuruhonyaRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, InitEntity.FLEETING_FRIEND.get(), FleetingFriendRenderer::new);

        // Props are drawn from their own Bedrock models, as items as everywhere else.
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, PropItemRenderer.ID, PropItemRenderer.Unbaked.MAP_CODEC);
        // The registry is typed loosely and vanilla's own registration asks for the writable one.
        WritableRegistry<BlockEntityRendererProvider<?, ?>> blockEntityRenderers =
            (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
        BlockEntityRenderers.register(blockEntityRenderers, InitBlockEntities.LABOR_BOARD.get(), context -> new LaborBoardRenderer());
        BlockEntityRenderers.register(blockEntityRenderers, InitBlockEntities.EXAM_DESK.get(), context -> new ExamDeskRenderer());
        BlockEntityRenderers.register(blockEntityRenderers, InitBlockEntities.SHOP.get(), context -> new PropBlockRenderer<>());
        // The handbook's props, pasted into its panels as the game pastes in a pet.
        PictureInPictureRendererRegistry.register(context -> new GuiPropRenderer());

        MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN,
            InitMenu.PET_BACKPACK.get(), PetBackpackScreen::new);
        FabricModNetworking.registerClient();
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientMusicStreamManager.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPhotoCache.clear());

        FabricReloadListeners.register(PackType.CLIENT_RESOURCES,
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "anim_loader"), new BedrockResourceLoader());
        FabricReloadListeners.register(PackType.CLIENT_RESOURCES, DataKinds.CLIENT.id(), DataKinds.CLIENT.listener());
    }
}
