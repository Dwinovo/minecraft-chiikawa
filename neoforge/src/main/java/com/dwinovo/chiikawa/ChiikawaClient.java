package com.dwinovo.chiikawa;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import com.dwinovo.chiikawa.client.anim.BedrockResourceLoader;
import com.dwinovo.chiikawa.client.anim.render.PropRenderer;
import com.dwinovo.chiikawa.client.anim.render.FleetingFriendRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.ChiikawaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.FuruhonyaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.HachiwareRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.KurimanjuRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.MomongaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.RakkoRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.ShisaRenderer;
import com.dwinovo.chiikawa.client.anim.render.impl.UsagiRenderer;
import com.dwinovo.chiikawa.client.music.ClientMusicStreamManager;
import com.dwinovo.chiikawa.client.photo.ClientPhotoCache;
import com.dwinovo.chiikawa.client.render.ExamDeskRenderer;
import com.dwinovo.chiikawa.client.render.LaborBoardRenderer;
import com.dwinovo.chiikawa.client.render.PropBlockRenderer;
import com.dwinovo.chiikawa.client.screen.PetBackpackScreen;
import com.dwinovo.chiikawa.client.screen.SettingsScreen;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitMenu;
import com.dwinovo.chiikawa.neoforge.mixin.ItemAccessor;
import com.dwinovo.chiikawa.pack.DataKinds;
import net.neoforged.neoforge.common.NeoForge;

// Client-only mod entry.
@Mod(value = Chiikawa.MODID, dist = Dist.CLIENT)
// Auto-register @SubscribeEvent methods.
@EventBusSubscriber(modid = Chiikawa.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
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
            registerItemExtensions();
        });
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(InitMenu.PET_BACKPACK.get(), PetBackpackScreen::new);
    }

    /**
     * Props are drawn from their own Bedrock models, as items as everywhere else. This
     * NeoForge has no event to give an item its client extensions, only the item's own
     * {@code initializeClient}; common items cannot override that, so they are handed
     * theirs here, where the event would have done it.
     */
    private static void registerItemExtensions() {
        IClientItemExtensions extensions = new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new PropItemRenderer();
                }
                return renderer;
            }
        };
        for (Supplier<? extends Item> prop : InitItems.PROPS) {
            ((ItemAccessor) prop.get()).chiikawa$setRenderProperties(extensions);
        }
    }

    /** The built-in item renderer NeoForge wants, handing each prop to {@link PropRenderer}. */
    private static final class PropItemRenderer extends BlockEntityWithoutLevelRenderer {
        private PropItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            PropRenderer.drawItem(stack, context, pose, buffers, light, overlay);
        }
    }

    @SubscribeEvent
    static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(InitBlockEntities.LABOR_BOARD.get(), context -> new LaborBoardRenderer());
        event.registerBlockEntityRenderer(InitBlockEntities.EXAM_DESK.get(), context -> new ExamDeskRenderer());
        event.registerBlockEntityRenderer(InitBlockEntities.SHOP.get(), context -> new PropBlockRenderer<>());
    }

    @SubscribeEvent
    static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        // Bakes the .geo.json / .animation.json into ModelLibrary + AnimationLibrary.
        // Without this the renderer's ModelLibrary.get(...) returns null and submit()
        // short-circuits — entity exists and is interactable but renders as nothing.
        event.registerReloadListener(new BedrockResourceLoader());
        event.registerReloadListener(DataKinds.CLIENT.listener());
    }
}
