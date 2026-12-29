package com.dwinovo.chiikawa.platform;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.menu.PetBackpackMenu;
import com.dwinovo.chiikawa.platform.services.INetworkHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;

public final class NeoForgeNetworkHelper implements INetworkHelper {
    @Override
    public void sendToClient(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }

    @Override
    public void openPetMenu(ServerPlayer player, AbstractPet pet) {
        MenuProvider menu = PetBackpackMenu.providerFor(pet);
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return menu.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opening) {
                return menu.createMenu(containerId, inventory, opening);
            }

            /** NeoForge's, on the provider: what the client's menu is opened with. */
            @Override
            public void writeClientSideData(AbstractContainerMenu opened, RegistryFriendlyByteBuf buffer) {
                PetBackpackMenu.OPENING_DATA.encode(buffer, pet.getId());
            }
        });
    }

    @Override
    public boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection.hasChannel(type);
    }
}
