package com.dwinovo.chiikawa.platform;

import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import com.dwinovo.chiikawa.platform.services.IRegistryHelper;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class FabricRegistryHelper implements IRegistryHelper {
    @Override
    public <T> Supplier<T> register(Registry<? super T> registry, Identifier id, Supplier<? extends T> factory) {
        T value = factory.get();
        Registry.register(registry, id, value);
        return () -> value;
    }

    @Override
    public void registerPoi(Identifier id, Supplier<? extends Block> block) {
        // Vanilla's own registration ties the block's states to the type; a plain registry entry would not.
        PoiTypes.register(ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id),
            ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1);
    }

    @Override
    public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(Identifier id,
            BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block) {
        BlockEntityType<T> type = FabricBlockEntityTypeBuilder.create(factory::apply, block.get()).build();
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, type);
        return () -> type;
    }

    @Override
    public void registerEntityDataSerializer(Identifier id, EntityDataSerializer<?> serializer) {
        // Fabric syncs a mod's serializers by id, as NeoForge does with its registry.
        FabricEntityDataRegistry.register(id, serializer);
    }

    @Override
    public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key, Identifier defaultId, boolean sync) {
        var builder = defaultId == null
            ? FabricRegistryBuilder.create(key)
            : FabricRegistryBuilder.createDefaulted(key, defaultId);
        if (sync) {
            builder.attribute(RegistryAttribute.SYNCED);
        }
        return builder.buildAndRegister();
    }

    @Override
    public void registerToEventBus(Object eventBus) {
        // Fabric doesn't use a mod event bus for registry entries.
    }
}
