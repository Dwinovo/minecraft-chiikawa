package com.dwinovo.chiikawa.platform;

import com.dwinovo.chiikawa.entity.impl.ChiikawaPet;
import com.dwinovo.chiikawa.entity.impl.FuruhonyaPet;
import com.dwinovo.chiikawa.entity.impl.HachiwarePet;
import com.dwinovo.chiikawa.entity.impl.KurimanjuPet;
import com.dwinovo.chiikawa.entity.impl.MomongaPet;
import com.dwinovo.chiikawa.entity.impl.RakkoPet;
import com.dwinovo.chiikawa.entity.impl.ShisaPet;
import com.dwinovo.chiikawa.entity.impl.UsagiPet;
import com.dwinovo.chiikawa.fleeting.FleetingFriend;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.platform.services.IEntityHelper;
import com.dwinovo.chiikawa.spawn.WildSpawning;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;

public class FabricEntityHelper implements IEntityHelper {
    @Override
    public void registerToEventBus(Object eventBus) {
        // Fabric doesn't use a mod event bus for entity attributes/spawn placements.
    }

    @Override
    public void registerAttributes() {
        FabricDefaultAttributeRegistry.register(InitEntity.USAGI_PET.get(), UsagiPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.HACHIWARE_PET.get(), HachiwarePet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.CHIIKAWA_PET.get(), ChiikawaPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.SHISA_PET.get(), ShisaPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.MOMONGA_PET.get(), MomongaPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.KURIMANJU_PET.get(), KurimanjuPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.RAKKO_PET.get(), RakkoPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.FURUHONYA_PET.get(), FuruhonyaPet.createAttributes().build());
        FabricDefaultAttributeRegistry.register(InitEntity.FLEETING_FRIEND.get(), FleetingFriend.createAttributes().build());
    }

    @Override
    public void registerSpawnPlacements() {
        registerSpawnPlacement(InitEntity.USAGI_PET.get());
        registerSpawnPlacement(InitEntity.HACHIWARE_PET.get());
        registerSpawnPlacement(InitEntity.CHIIKAWA_PET.get());
        registerSpawnPlacement(InitEntity.SHISA_PET.get());
        registerSpawnPlacement(InitEntity.MOMONGA_PET.get());
        registerSpawnPlacement(InitEntity.KURIMANJU_PET.get());
        registerSpawnPlacement(InitEntity.RAKKO_PET.get());
        registerSpawnPlacement(InitEntity.FURUHONYA_PET.get());
    }

    private static <T extends Animal> void registerSpawnPlacement(net.minecraft.world.entity.EntityType<T> type) {
        SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            WildSpawning::canSpawn);
    }
}
