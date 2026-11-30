package com.dwinovo.chiikawa.client.compat.patpat;

import com.dwinovo.chiikawa.platform.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Lets a player pat a pet with LopyMine's PatPat mod the way they pat a cow.
 *
 * <p>PatPat draws its hand from a hook on every entity renderer, but it only ends a pat
 * (squashing the entity and dropping the pat once it has run out) from hooks on
 * {@code LivingEntityRenderer} and a few others. A pet's renderer is none of those, so
 * without this the hand would never go away. The renderer calls {@link #squashIfPatted}
 * where {@code LivingEntityRenderer} would have been hooked: body turned, origin at the feet.
 *
 * <p>This class never touches a PatPat class; {@link PatPatBridge} does, and is only
 * loaded when PatPat is installed, so the mod runs without it.
 */
public final class PatPatCompat {

    private static final boolean LOADED = Services.PLATFORM.isModLoaded("patpat");

    private PatPatCompat() {
    }

    /** Squashes the entity if it is being patted, and ends the pat if it has run out. */
    public static void squashIfPatted(Entity entity, PoseStack poseStack, float partialTick) {
        if (LOADED && entity instanceof LivingEntity living) {
            PatPatBridge.squashIfPatted(living, poseStack, partialTick);
        }
    }
}
