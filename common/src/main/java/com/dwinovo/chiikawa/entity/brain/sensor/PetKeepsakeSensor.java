package com.dwinovo.chiikawa.entity.brain.sensor;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Cue;
import com.dwinovo.chiikawa.entity.brain.errand.view.PickableItem;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.keepsake.KeepsakeSettings;
import com.dwinovo.chiikawa.keepsake.PetKeepsakes;
import com.dwinovo.chiikawa.utils.Utils;
import com.google.common.collect.ImmutableSet;
import java.util.Comparator;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;

/**
 * Has a pet that has had a keepsake look in its bag, once a second. While there is none of its own there, it remembers
 * where one of them lies if it can see it, and, as {@link KeepsakeSettings} says how often, that it is looking for it.
 * A pet whose keepsake is back shows it is glad, once.
 */
public class PetKeepsakeSensor extends Sensor<AbstractPet> {
    @Override
    public Set<MemoryModuleType<?>> requires() {
        return ImmutableSet.of(InitMemory.KEEPSAKE_ON_MIND.get(), InitMemory.KEEPSAKE_SEEN.get());
    }

    @Override
    protected void doTick(ServerLevel level, AbstractPet pet) {
        PetKeepsakes keepsakes = pet.keepsakes();
        long now = level.getGameTime();
        if (keepsakes.look(pet.getBackpack(), now)) {
            PetMind.cue(pet, new Cue.Reunited());
        }
        Brain<AbstractPet> brain = pet.getBrain();
        OptionalLong since = keepsakes.missingSince();
        Optional<KeepsakeSettings> settings = KeepsakeSettings.current();
        if (since.isEmpty() || settings.isEmpty()) {
            brain.eraseMemory(InitMemory.KEEPSAKE_ON_MIND.get());
            brain.eraseMemory(InitMemory.KEEPSAKE_SEEN.get());
            return;
        }
        lying(level, pet, settings.get().sightRadius()).ifPresentOrElse(
            found -> brain.setMemory(InitMemory.KEEPSAKE_SEEN.get(), found),
            () -> brain.eraseMemory(InitMemory.KEEPSAKE_SEEN.get()));
        boolean fresh = now - since.getAsLong() < (long) settings.get().searchDays() * Level.TICKS_PER_DAY;
        if (fresh || pet.getRandom().nextFloat() < settings.get().rememberChance()) {
            brain.setMemoryWithExpiry(InitMemory.KEEPSAKE_ON_MIND.get(), Unit.INSTANCE, settings.get().thoughtTicks());
        }
    }

    /** @return the nearest keepsake of the pet's own that it can see lying and could get to */
    private static Optional<ItemEntity> lying(ServerLevel level, AbstractPet pet, int radius) {
        return level.getEntitiesOfClass(ItemEntity.class, pet.getBoundingBox().inflate(radius), ItemEntity::isAlive).stream()
            .filter(item -> PickableItem.keepsake(pet, item).isPresent() && pet.hasLineOfSight(item))
            .sorted(Comparator.comparingDouble(pet::distanceToSqr))
            .filter(item -> Utils.canReach(pet, item.blockPosition()))
            .findFirst();
    }
}
