package com.dwinovo.chiikawa.entity.brain.sensor;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.episode.Casting;
import com.dwinovo.chiikawa.init.InitMemory;
import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;

/**
 * Looks at the pets around and now and then thinks of an episode to set off with them, each with its own chance per look
 * (see {@code EpisodeTrigger.Encounter}). The idea is remembered until the next look; whether the pet acts on it is up to
 * its errands.
 *
 * <p>Reads the pets the vanilla sensor already sees rather than searching the level again. Leaves the pet alone while it is
 * in an episode already.
 */
public class PetSocialSensor extends Sensor<AbstractPet> {
    /** Every two seconds: often enough to catch a pet in passing, rarely enough to be cheap. */
    private static final int SCAN_RATE = 40;

    public PetSocialSensor() {
        super(SCAN_RATE);
    }

    @Override
    public Set<MemoryModuleType<?>> requires() {
        return ImmutableSet.of(InitMemory.ENCOUNTER.get(), MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
    }

    @Override
    protected void doTick(ServerLevel level, AbstractPet pet) {
        if (pet.getMind().errands().social()) {
            return;
        }
        Casting.encounter(pet, level.getGameTime())
            .ifPresent(found -> pet.getBrain().setMemoryWithExpiry(InitMemory.ENCOUNTER.get(), found, SCAN_RATE));
    }
}
