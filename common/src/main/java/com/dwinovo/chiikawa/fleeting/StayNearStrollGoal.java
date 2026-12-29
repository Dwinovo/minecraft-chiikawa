package com.dwinovo.chiikawa.fleeting;

import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A few steps here and there, while its pet is by. */
final class StayNearStrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int ACROSS = 3;
    private static final int UP = 2;

    StayNearStrollGoal(FleetingFriend friend, double speed) {
        super(friend, speed);
    }

    @Nullable
    @Override
    protected Vec3 getPosition() {
        return DefaultRandomPos.getPos(mob, ACROSS, UP);
    }
}
