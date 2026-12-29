package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.happening.Happening;
import com.dwinovo.chiikawa.init.InitEntity;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;

/**
 * Has a pet that eats what a {@link PetSplit} names split into that split's friends, unless some of its friends are still
 * about. Listens for what happens, so that eating knows nothing of it.
 */
public final class Splitting {
    private static final long DAY_TICKS = 24000L;
    /** How far behind the pet the friends come out, and how far apart round it, in degrees. */
    private static final double BEHIND = 1.0;
    private static final float APART = 40.0F;

    private Splitting() {
    }

    /** Server-side. */
    public static void heard(Happening happening) {
        if (!(happening instanceof Happening.Ate ate) || !(ate.pet().level() instanceof ServerLevel level)) {
            return;
        }
        PetSplit.of(BuiltInRegistries.ENTITY_TYPE.getKey(ate.pet().getType()),
                BuiltInRegistries.ITEM.getKey(ate.food().getItem()))
            .filter(split -> FleetingFriend.of(level, ate.pet().getUUID()).isEmpty())
            .ifPresent(split -> comeOut(level, ate, split.getKey(), split.getValue().friends()));
    }

    private static void comeOut(ServerLevel level, Happening.Ate ate, ResourceLocation splitId,
            List<PetSplit.Friend> friends) {
        int toSunrise = (int) (DAY_TICKS - Math.floorMod(level.getDayTime(), DAY_TICKS));
        for (int i = 0; i < friends.size(); i++) {
            FleetingFriend friend = InitEntity.FLEETING_FRIEND.get().create(level);
            if (friend == null) {
                return;
            }
            float yaw = ate.pet().yBodyRot + 180.0F + (i - (friends.size() - 1) / 2.0F) * APART;
            Vec3 pet = ate.pet().position();
            Vec3 spot = pet.add(Vec3.directionFromRotation(0.0F, yaw).scale(BEHIND));
            friend.moveTo(spot.x, spot.y, spot.z, ate.pet().getYRot(), 0.0F);
            if (!level.noCollision(friend)) {
                friend.moveTo(pet.x, pet.y, pet.z, ate.pet().getYRot(), 0.0F);
            }
            friend.finalizeSpawn(level, level.getCurrentDifficultyAt(friend.blockPosition()), MobSpawnType.MOB_SUMMONED,
                null);
            friend.comeOutOf(ate.pet(), splitId, friends.get(i), Math.min(toSunrise, friends.get(i).maxLifeTicks()));
            level.addFreshEntity(friend);
            level.sendParticles(ParticleTypes.POOF, friend.getX(), friend.getY(0.5), friend.getZ(), 8, 0.2, 0.3, 0.2, 0.02);
        }
    }
}
