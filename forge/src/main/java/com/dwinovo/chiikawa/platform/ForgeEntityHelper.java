package com.dwinovo.chiikawa.platform;

import com.dwinovo.chiikawa.entity.impl.ChiikawaPet;
import com.dwinovo.chiikawa.entity.impl.FuruhonyaPet;
import com.dwinovo.chiikawa.entity.impl.HachiwarePet;
import com.dwinovo.chiikawa.entity.impl.KurimanjuPet;
import com.dwinovo.chiikawa.entity.impl.MomongaPet;
import com.dwinovo.chiikawa.entity.impl.RakkoPet;
import com.dwinovo.chiikawa.entity.impl.ShisaPet;
import com.dwinovo.chiikawa.entity.impl.UsagiPet;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.fleeting.FleetingFriend;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.platform.services.IEntityHelper;
import com.dwinovo.chiikawa.spawn.WildSpawning;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public class ForgeEntityHelper implements IEntityHelper {
    @Override
    public void registerToEventBus(Object eventBus) {
        IEventBus bus = (IEventBus) eventBus;
        bus.addListener(this::onEntityAttributeCreation);
        bus.addListener(this::onSpawnPlacementRegister);
    }

    @Override
    public void registerAttributes() {
        // No-op; Forge uses events.
    }

    @Override
    public void registerSpawnPlacements() {
        // No-op; Forge uses events.
    }

    private void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(InitEntity.USAGI_PET.get(), UsagiPet.createAttributes().build());
        event.put(InitEntity.HACHIWARE_PET.get(), HachiwarePet.createAttributes().build());
        event.put(InitEntity.CHIIKAWA_PET.get(), ChiikawaPet.createAttributes().build());
        event.put(InitEntity.SHISA_PET.get(), ShisaPet.createAttributes().build());
        event.put(InitEntity.MOMONGA_PET.get(), MomongaPet.createAttributes().build());
        event.put(InitEntity.KURIMANJU_PET.get(), KurimanjuPet.createAttributes().build());
        event.put(InitEntity.RAKKO_PET.get(), RakkoPet.createAttributes().build());
        event.put(InitEntity.FURUHONYA_PET.get(), FuruhonyaPet.createAttributes().build());
        event.put(InitEntity.FLEETING_FRIEND.get(), FleetingFriend.createAttributes().build());
    }

    private void onSpawnPlacementRegister(SpawnPlacementRegisterEvent event) {
        registerSpawnPlacement(event, InitEntity.USAGI_PET.get());
        registerSpawnPlacement(event, InitEntity.HACHIWARE_PET.get());
        registerSpawnPlacement(event, InitEntity.CHIIKAWA_PET.get());
        registerSpawnPlacement(event, InitEntity.SHISA_PET.get());
        registerSpawnPlacement(event, InitEntity.MOMONGA_PET.get());
        registerSpawnPlacement(event, InitEntity.KURIMANJU_PET.get());
        registerSpawnPlacement(event, InitEntity.RAKKO_PET.get());
        registerSpawnPlacement(event, InitEntity.FURUHONYA_PET.get());
    }

    private static <T extends Animal> void registerSpawnPlacement(SpawnPlacementRegisterEvent event, EntityType<T> entity) {
        event.register(entity, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            WildSpawning::canSpawn, SpawnPlacementRegisterEvent.Operation.OR);
    }

    @Override
    public Entity changeDimension(Entity entity, ServerLevel destination, Vec3 position, float yRot, float xRot) {
        // Not through changeDimension(ServerLevel), where a pet notes where it crossed to.
        return AbstractPet.crossing(entity, () -> entity.changeDimension(destination, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity moving, ServerLevel level, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(position, Vec3.ZERO, yRot, xRot);
            }

            @Override
            public Entity placeEntity(Entity moving, ServerLevel from, ServerLevel to, float yaw,
                    Function<Boolean, Entity> repositionEntity) {
                // Placed where asked, with no portal or platform built around it.
                return repositionEntity.apply(false);
            }
        }));
    }
}
