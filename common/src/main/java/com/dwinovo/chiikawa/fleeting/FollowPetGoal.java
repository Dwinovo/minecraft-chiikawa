package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.entity.AbstractPet;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/** A friend that has fallen behind walks after its pet, as the game's young follow their parent. */
final class FollowPetGoal extends Goal {
    private static final int REPATH_TICKS = 10;

    private final FleetingFriend friend;
    private final double speed;
    @Nullable
    private AbstractPet pet;
    private int untilRepath;

    FollowPetGoal(FleetingFriend friend, double speed) {
        this.friend = friend;
        this.speed = speed;
    }

    @Override
    public boolean canUse() {
        pet = friend.pet().filter(this::behind).orElse(null);
        return pet != null;
    }

    @Override
    public boolean canContinueToUse() {
        return pet != null && pet.isAlive() && behind(pet);
    }

    private boolean behind(AbstractPet followed) {
        double near = friend.split().map(PetSplit::followDistance).orElse(0.0);
        return friend.distanceToSqr(followed) > near * near;
    }

    @Override
    public void start() {
        untilRepath = 0;
    }

    @Override
    public void stop() {
        pet = null;
        friend.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (--untilRepath <= 0) {
            untilRepath = adjustedTickDelay(REPATH_TICKS);
            friend.getNavigation().moveTo(pet, speed);
        }
    }
}
