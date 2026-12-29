package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.anim.runtime.AnimationSource;

/**
 * What a fleeting friend's animation controller picks by.
 *
 * @param animations the animations it moves by, on its own model
 * @param walking whether it is on the move
 */
public record Gait(AnimationSource animations, boolean walking) {
}
