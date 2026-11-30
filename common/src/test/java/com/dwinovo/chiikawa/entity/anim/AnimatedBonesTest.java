package com.dwinovo.chiikawa.entity.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dwinovo.chiikawa.testing.AnimationFiles;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Every bone an animation drives is a bone of the model it is played on. The renderer bakes a character's animations
 * against the model of the same name and passes over a bone that model does not have without a word, so an animation
 * that drives a bone the model lost moves nothing there, and nobody sees why: seven characters did that for months.
 */
class AnimatedBonesTest {
    @Test
    void everyBoneAnAnimationDrivesIsInItsCharactersModel() {
        Set<String> missing = new TreeSet<>();
        AnimationFiles.driven().forEach((character, animations) -> {
            Set<String> model = AnimationFiles.modelBones(character);
            animations.forEach((animation, bones) -> bones.stream().filter(bone -> !model.contains(bone))
                .forEach(bone -> missing.add(character + " " + animation + " " + bone)));
        });

        assertEquals(Set.of(), missing, "driven by an animation (character animation bone) and not in the character's model");
    }
}
