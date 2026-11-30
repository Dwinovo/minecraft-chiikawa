package com.dwinovo.chiikawa.client.compat.patpat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lopymine.patpat.client.render.PatPatClientRenderer;
import net.minecraft.world.entity.LivingEntity;

/** The one class that names PatPat. Only {@link PatPatCompat} calls it, and only when PatPat is loaded. */
final class PatPatBridge {

    private PatPatBridge() {
    }

    static void squashIfPatted(LivingEntity entity, PoseStack poseStack, float partialTick) {
        PatPatClientRenderer.scaleEntityIfPatted(entity, poseStack, partialTick);
    }
}
