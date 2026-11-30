package com.dwinovo.chiikawa.client.anim.render.impl;

import com.dwinovo.chiikawa.client.anim.render.ChiikawaEntityRenderer;
import com.dwinovo.chiikawa.client.anim.render.ShownDuring;
import com.dwinovo.chiikawa.entity.impl.ChiikawaPet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Chiikawa's renderer. Its face is bones, as Usagi's and Hachiware's are, so it blinks with
 * the shared {@code blink} loop. Its mouth opens as Usagi's does: the ω ({@code Mouth})
 * stays as the upper lip, and the opening under its middle ({@code Mouth3}) grows down out
 * of it — there only while an {@code open_mouth} animation plays.
 *
 * <p>Its faces are the ones the series gives it: pleased, its eyes shut in two arcs; hurt,
 * it cries, eyes screwed up and tears running, as it does whenever something goes wrong, and
 * frightened it cries the same way; yawning, its eyes screwed shut; puzzled, a drop of sweat;
 * brought back, laughing and crying at once. At an exam it sweats when it gets stuck.
 */
public class ChiikawaRenderer extends ChiikawaEntityRenderer<ChiikawaPet> {
    public ChiikawaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, "chiikawa");
        addBoneVisibilityRule("Mouth3", state -> isTalking(state));
        addBoneVisibilityRule("HappyEyes", ShownDuring.any("happy", "sleep", "revive"));
        addBoneVisibilityRule("CryEyes", ShownDuring.any("hurt", "yawn", "cry"));
        addBoneVisibilityRule("Tears", ShownDuring.any("hurt", "cry", "revive"));
        addBoneVisibilityRule("Sweat", ShownDuring.any("confused", "scratch_head", "exam"));
    }
}
