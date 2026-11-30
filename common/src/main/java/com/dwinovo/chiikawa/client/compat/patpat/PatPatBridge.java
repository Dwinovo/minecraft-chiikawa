package com.dwinovo.chiikawa.client.compat.patpat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lopymine.patpat.client.render.PatPatClientRenderer;
import net.lopymine.patpat.utils.mixin.EntityRenderStateWithParent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;

/** The one class that names PatPat. Only {@link PatPatCompat} calls it, and only when PatPat is loaded. */
final class PatPatBridge {

    private PatPatBridge() {
    }

    /** PatPat keeps the entity and the tick of every render state it is given; its own hook reads them the same way. */
    static void squashIfPatted(EntityRenderState state, PoseStack poseStack) {
        EntityRenderStateWithParent patted = (EntityRenderStateWithParent) state;
        if (patted.patPat$getEntity() instanceof LivingEntity living) {
            PatPatClientRenderer.scaleEntityIfPatted(living, poseStack, patted.patPat$getTickDelta());
        }
    }
}
