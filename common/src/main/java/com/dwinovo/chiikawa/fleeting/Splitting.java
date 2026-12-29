package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.happening.Happening;
import com.dwinovo.chiikawa.init.InitEntity;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Has a pet that eats what a {@link PetSplit} names split, by that split's chance, into its friends, unless some of its
 * friends are still about. Listens for what happens, so that eating knows nothing of it.
 */
public final class Splitting {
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
            .filter(split -> level.getRandom().nextFloat() < split.getValue().chance())
            .ifPresent(split -> comeOut(level, ate, split.getKey(), split.getValue()));
    }

    private static void comeOut(ServerLevel level, Happening.Ate ate, ResourceLocation splitId, PetSplit split) {
        List<PetSplit.Friend> friends = split.friends();
        for (int i = 0; i < friends.size(); i++) {
            FleetingFriend friend = InitEntity.FLEETING_FRIEND.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (friend == null) {
                return;
            }
            float yaw = ate.pet().yBodyRot + 180.0F + (i - (friends.size() - 1) / 2.0F) * APART;
            Vec3 pet = ate.pet().position();
            Vec3 spot = pet.add(Vec3.directionFromRotation(0.0F, yaw).scale(BEHIND));
            friend.snapTo(spot.x, spot.y, spot.z, ate.pet().getYRot(), 0.0F);
            if (!level.noCollision(friend)) {
                friend.snapTo(pet.x, pet.y, pet.z, ate.pet().getYRot(), 0.0F);
            }
            friend.finalizeSpawn(level, level.getCurrentDifficultyAt(friend.blockPosition()), EntitySpawnReason.MOB_SUMMONED,
                null);
            friend.comeOutOf(ate.pet(), splitId, split, friends.get(i));
            level.addFreshEntity(friend);
            level.sendParticles(ParticleTypes.POOF, friend.getX(), friend.getY(0.5), friend.getZ(), 8, 0.2, 0.3, 0.2, 0.02);
        }
    }
}
