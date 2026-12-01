package com.dwinovo.chiikawa.entity.anim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.anim.baked.BakedAnimation;
import com.dwinovo.chiikawa.anim.baked.BakedBone;
import com.dwinovo.chiikawa.anim.baked.BakedModel;
import com.dwinovo.chiikawa.anim.controller.BlendMode;
import com.dwinovo.chiikawa.anim.molang.MolangContext;
import com.dwinovo.chiikawa.anim.pose.BedrockRotation;
import com.dwinovo.chiikawa.anim.runtime.AnimationChannel;
import com.dwinovo.chiikawa.anim.runtime.PoseSampler;
import com.dwinovo.chiikawa.testing.AnimationFiles;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * In every animation of every pet the head stays on the neck: the neck point (the pivot of Head) carried along by the
 * head chain and carried along by the torso are one point, give or take the head sinking into the shoulders. Sampled
 * with the game's own {@link PoseSampler} on the game's own bakes, and composed bone by bone as the renderer composes
 * them ({@code T(pivot + dPos) * R(rest + delta) * S * T(-pivot)}, turned in {@link BedrockRotation}'s order). Every
 * channel of every animation is sampled, none is skipped; the Molang-driven ones read every input as zero.
 */
class HeadOnNeckTest {
    private static final int SAMPLES = 40;
    /** How far the head may be off the torso sideways or float above it, in pixels. */
    private static final float TOLERANCE = 0.35f;

    /** The head minus the torso at the neck, in the torso's frame, at one time of one animation. */
    record Gap(String character, String animation, float time, Vector3f d) {
        /** The sideways gap or the float above the torso; sinking (negative y) is a dip into the shoulders and allowed. */
        float size() {
            return Math.max((float) Math.hypot(d.x, d.z), d.y);
        }

        @Override
        public String toString() {
            return String.format("%s %s at %.3fs: d = (%.2f, %.2f, %.2f), off by %.2f px", character, animation, time, d.x, d.y, d.z, size());
        }
    }

    @Test
    void theHeadStaysOnTheNeckInEveryAnimation() {
        List<String> off = new ArrayList<>();
        for (Gap gap : worstGapOfEachAnimation().values()) {
            if (gap.size() > TOLERANCE) {
                off.add(gap.toString());
            }
        }
        assertTrue(off.isEmpty(), "the head is off the torso by more than " + TOLERANCE + " px (x sideways, y up the torso, z sideways):\n"
            + String.join("\n", off));
    }

    /** @return the worst sample of each animation of each character, keyed "character animation" */
    static Map<String, Gap> worstGapOfEachAnimation() {
        Map<String, Gap> worst = new TreeMap<>();
        for (String character : AnimationFiles.made().keySet()) {
            BakedModel model = AnimationFiles.bakedModel(character);
            int head = model.boneIndex.get("Head");
            int body = model.boneIndex.get("Body");
            BakedBone neck = model.bones[head];
            Vector3f point = new Vector3f(neck.pivotX, neck.pivotY, neck.pivotZ);
            for (Map.Entry<String, BakedAnimation> animation : AnimationFiles.bakedAnimations(character).entrySet()) {
                BakedAnimation baked = animation.getValue();
                for (int i = 0; i < SAMPLES; i++) {
                    float time = baked.durationSec * i / (SAMPLES - 1);
                    float[] pose = new float[model.bones.length * PoseSampler.FLOATS_PER_BONE];
                    PoseSampler.resetIdentity(pose, model.bones.length);
                    // Started at zero and not looping, so the sampler reads exactly this time.
                    PoseSampler.sample(new AnimationChannel(baked, 0L, false), BlendMode.OVERRIDE,
                        Math.round(time * 1.0e9), new MolangContext(), pose);

                    Matrix4f viaBody = chain(model, pose, body);
                    Vector3f d = chain(model, pose, head).transformPosition(new Vector3f(point))
                        .sub(viaBody.transformPosition(new Vector3f(point)));
                    // Into the torso's frame, so that up is up the torso: undo the turn of the Body chain.
                    d.rotate(viaBody.getNormalizedRotation(new Quaternionf()).conjugate());
                    worst.merge(character + " " + animation.getKey(), new Gap(character, animation.getKey(), time, d),
                        (a, b) -> b.size() > a.size() ? b : a);
                }
            }
        }
        return worst;
    }

    /** The transform of the bones from the root down to {@code target}, the target's own included, as the renderer composes it. */
    private static Matrix4f chain(BakedModel model, float[] pose, int target) {
        List<Integer> bones = new ArrayList<>();
        for (int idx = target; idx >= 0; idx = model.bones[idx].parentIdx) {
            bones.add(0, idx);
        }
        Matrix4f m = new Matrix4f();
        Quaternionf turn = new Quaternionf();
        for (int idx : bones) {
            BakedBone bone = model.bones[idx];
            int base = idx * PoseSampler.FLOATS_PER_BONE;
            m.translate(bone.pivotX + pose[base + 3], bone.pivotY + pose[base + 4], bone.pivotZ + pose[base + 5]);
            m.rotate(BedrockRotation.of(turn, bone.restRotX + pose[base], bone.restRotY + pose[base + 1], bone.restRotZ + pose[base + 2]));
            m.scale(pose[base + 6], pose[base + 7], pose[base + 8]);
            m.translate(-bone.pivotX, -bone.pivotY, -bone.pivotZ);
        }
        return m;
    }
}
