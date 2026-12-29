package com.dwinovo.chiikawa.client.anim.render;

import com.dwinovo.chiikawa.anim.baked.BakedModel;
import com.dwinovo.chiikawa.anim.controller.BlendMode;
import com.dwinovo.chiikawa.anim.controller.ControllerConfig;
import com.dwinovo.chiikawa.anim.controller.ControllerRoster;
import com.dwinovo.chiikawa.anim.runtime.AnimationClock;
import com.dwinovo.chiikawa.client.anim.AnimationLibrary;
import com.dwinovo.chiikawa.client.anim.ModelLibrary;
import com.dwinovo.chiikawa.entity.anim.PetControllers;
import com.dwinovo.chiikawa.entity.anim.PetLocomotion;
import com.dwinovo.chiikawa.fleeting.FleetingFriend;
import com.dwinovo.chiikawa.fleeting.Gait;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Draws a fleeting friend: the model and texture of the name it was synced with, every bone as it was made, standing
 * and walking by the animations of the character it takes after.
 */
public class FleetingFriendRenderer extends EntityRenderer<FleetingFriend, ChiikawaRenderState> {
    private static final float TRANSITION_SEC = 0.16f;

    private final BedrockBody body = new BedrockBody();
    private final ControllerRoster<Gait> controllers = new ControllerRoster<>();

    public FleetingFriendRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = BedrockBody.SHADOW_RADIUS;
        controllers.add(new ControllerConfig<>(PetControllers.MAIN, BlendMode.OVERRIDE, TRANSITION_SEC,
            gait -> gait.animations().firstOf(gait.walking() ? List.of("walk", "idle") : List.of("idle"))));
    }

    @Override
    public ChiikawaRenderState createRenderState() {
        return new ChiikawaRenderState();
    }

    @Override
    public void extractRenderState(FleetingFriend friend, ChiikawaRenderState state, float partialTick) {
        super.extractRenderState(friend, state, partialTick);
        // The game hands the same state to one friend after another: nothing to draw until this one says what it is.
        state.modelKey = null;
        friend.model().ifPresent(model -> friend.animations().ifPresent(animations -> {
            BakedModel baked = ModelLibrary.get(model);
            if (baked == null) {
                return;
            }
            state.modelKey = model;
            state.texture = BedrockBody.textureOf(model);
            BedrockBody.read(friend, state, partialTick);
            long nowNs = AnimationClock.fromTicks(friend.tickCount, partialTick);
            state.pose.animationTimeNs = nowNs;
            boolean walking = PetLocomotion.fromWalkSpeed(state.pose.walkSpeed) != PetLocomotion.IDLE;
            state.pose.controllerSnapshots = friend.animator().advance(controllers,
                new Gait(AnimationLibrary.on(animations, model), walking), friend.getUUID().getLeastSignificantBits(),
                nowNs, baked.bakeStamp, AnimationLibrary.on(animations, model));
        }));
    }

    @Override
    protected float getShadowRadius(ChiikawaRenderState state) {
        return super.getShadowRadius(state) * state.scale;
    }

    @Override
    public void submit(ChiikawaRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.modelKey != null) {
            body.submit(state, List.of(), poseStack, collector);
        }
        super.submit(state, poseStack, collector, camera);
    }
}
