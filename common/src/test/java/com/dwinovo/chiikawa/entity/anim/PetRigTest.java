package com.dwinovo.chiikawa.entity.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.anim.baked.BakedBone;
import com.dwinovo.chiikawa.anim.baked.BakedModel;
import com.dwinovo.chiikawa.testing.AnimationFiles;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Every pet is rigged as Hachiware is: the torso rides in the upper body, which leans about the bottom of the torso, and
 * the head chain turns about the neck. Seven of the eight were once hung otherwise (torso from DownBody, UpBody at the
 * feet, head turned at its own middle), so any lean slid the head off the body.
 */
class PetRigTest {
    private static final String HACHIWARE = "hachiware";
    private static final List<String> BONES = List.of("UpBody", "UpperBody", "Body", "AllHead", "MHead", "Head");

    @Test
    void everyPetIsRiggedAsHachiwareIs() {
        List<String> wrong = new ArrayList<>();
        assertEquals(8, AnimationFiles.made().size(), "the characters with animation files");
        for (String character : AnimationFiles.made().keySet()) {
            BakedModel model = AnimationFiles.bakedModel(character);
            List<String> lost = BONES.stream().filter(name -> !model.boneIndex.containsKey(name)).toList();
            if (!lost.isEmpty()) {
                wrong.add(character + " has no bone " + lost);
                continue;
            }
            for (String below : List.of("Body", "AllHead")) {
                if (!isDescendant(model, below, "UpBody")) {
                    wrong.add(character + ": " + below + " is not under UpBody, so a lean of UpBody does not carry it");
                }
            }
            BakedBone allHead = bone(model, "AllHead");
            for (String name : List.of("MHead", "Head")) {
                if (!samePivot(allHead, bone(model, name))) {
                    wrong.add(character + ": " + name + " pivots at " + pivot(bone(model, name)) + " and AllHead at "
                        + pivot(allHead) + ", so the head chain does not turn about one neck");
                }
            }
            // Hachiware, whose rig the rest copy, keeps UpBody and UpperBody 0.5 px apart in depth (and 0.05 in height): the
            // models are not to be touched for this, and HeadOnNeckTest holds that its head stays on the neck all the same.
            if (!HACHIWARE.equals(character) && !samePivot(bone(model, "UpBody"), bone(model, "UpperBody"))) {
                wrong.add(character + ": UpBody pivots at " + pivot(bone(model, "UpBody")) + " and UpperBody at "
                    + pivot(bone(model, "UpperBody")) + ", so the two do not bend at one waist");
            }
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
    }

    private static BakedBone bone(BakedModel model, String name) {
        return model.bones[model.boneIndex.get(name)];
    }

    private static boolean isDescendant(BakedModel model, String name, String ancestor) {
        for (int idx = bone(model, name).parentIdx; idx >= 0; idx = model.bones[idx].parentIdx) {
            if (model.bones[idx].name.equals(ancestor)) {
                return true;
            }
        }
        return false;
    }

    private static boolean samePivot(BakedBone a, BakedBone b) {
        return Math.abs(a.pivotX - b.pivotX) < 1.0e-4f && Math.abs(a.pivotY - b.pivotY) < 1.0e-4f
            && Math.abs(a.pivotZ - b.pivotZ) < 1.0e-4f;
    }

    private static String pivot(BakedBone bone) {
        return "(" + bone.pivotX + ", " + bone.pivotY + ", " + bone.pivotZ + ")";
    }
}
