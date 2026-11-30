package com.dwinovo.chiikawa.client.anim.render.impl;

import com.dwinovo.chiikawa.client.anim.render.ChiikawaEntityRenderer;
import com.dwinovo.chiikawa.client.anim.render.ShownDuring;
import com.dwinovo.chiikawa.client.anim.render.layer.BagLayer;
import com.dwinovo.chiikawa.entity.impl.ShisaPet;
import com.dwinovo.chiikawa.item.BagItem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Shisa's renderer. Its face is bones: it blinks with the shared {@code blink} loop, and the
 * opening under its mouth ({@code Mouth3}) shows only while an {@code open_mouth} animation
 * plays. Its tail curls out further than a rucksack reaches, so under one it is tucked away
 * rather than poking through the pack, as Momonga's is. Every other pet's tail is short
 * enough to be covered by the pack itself.
 *
 * <p>Its faces: pleased, eyes crinkled under its brows, and the same when it yawns; hurt or
 * puzzled, no tears, a fluster and a drop of sweat; brought back, so glad it cries.
 */
public class ShisaRenderer extends ChiikawaEntityRenderer<ShisaPet> {
    public ShisaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, "shisa");
        addBoneVisibilityRule("Mouth3", state -> isTalking(state));
        addBoneVisibilityRule("tail", state -> BagLayer.wearOf(state) != BagItem.Wear.ON_BACK);
        addBoneVisibilityRule("HappyEyes", ShownDuring.any("happy", "yawn", "sleep", "revive"));
        addBoneVisibilityRule("Tears", ShownDuring.any("revive"));
        addBoneVisibilityRule("Sweat", ShownDuring.any("hurt", "confused", "scratch_head"));
    }
}
