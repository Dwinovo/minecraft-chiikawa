package com.dwinovo.chiikawa.client.anim;

import com.dwinovo.chiikawa.anim.baked.BakedAnimation;
import com.dwinovo.chiikawa.anim.baked.BakedModel;
import com.dwinovo.chiikawa.anim.compile.AnimationBaker;
import com.dwinovo.chiikawa.anim.runtime.AnimationSource;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Process-wide registry of baked animations, keyed by
 * {@code <namespace>:<file>/<anim_name>}. Populated by
 * {@link com.dwinovo.chiikawa.client.anim.BedrockResourceLoader} during
 * resource reload, read by entity renderers / animators each frame.
 *
 * <p>An animation file is baked against the model of its own name as it loads. Another model may move by it too, see
 * {@link #on}: it is baked against that model the first time it is asked for, since a bone's place in one model is not
 * its place in another.
 *
 * <p>Everything is replaced at once on reload, so callers can safely cache the
 * snapshot they obtained for the duration of a single frame.
 */
public final class AnimationLibrary {

    /** A file of animations on a model that is not the one of its name. */
    private record Borrowed(ResourceLocation file, ResourceLocation model) {
    }

    private record Loaded(Map<ResourceLocation, BakedAnimation> animations, Map<ResourceLocation, JsonObject> files,
                          Map<Borrowed, Map<String, BakedAnimation>> borrowed) {
    }

    private static volatile Loaded loaded = new Loaded(Map.of(), Map.of(), new ConcurrentHashMap<>());

    private AnimationLibrary() {}

    public static BakedAnimation get(ResourceLocation id) {
        return loaded.animations.get(id);
    }

    /**
     * @param file the animation file, by the name of the model it was made for
     * @param model the model that moves by it
     * @return that file's animations as they are on that model
     */
    public static AnimationSource on(ResourceLocation file, ResourceLocation model) {
        return name -> {
            Loaded now = loaded;
            return now.borrowed.computeIfAbsent(new Borrowed(file, model), key -> {
                BakedModel target = ModelLibrary.get(key.model);
                JsonObject root = now.files.get(key.file);
                return target == null || root == null ? Map.of() : AnimationBaker.bake(root, target);
            }).get(name);
        };
    }

    /**
     * Replaces the registry contents. Called by the resource loader, after the models have been.
     *
     * @param animations every file's animations, on the model of its name
     * @param files the files as read, by the name of that model
     */
    public static void replaceAll(Map<ResourceLocation, BakedAnimation> animations,
                                  Map<ResourceLocation, JsonObject> files) {
        loaded = new Loaded(new ConcurrentHashMap<>(animations), new ConcurrentHashMap<>(files), new ConcurrentHashMap<>());
    }
}
