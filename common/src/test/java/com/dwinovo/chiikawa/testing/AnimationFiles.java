package com.dwinovo.chiikawa.testing;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.anim.baked.BakedAnimation;
import com.dwinovo.chiikawa.anim.baked.BakedModel;
import com.dwinovo.chiikawa.anim.compile.AnimationBaker;
import com.dwinovo.chiikawa.anim.compile.ModelBaker;
import com.dwinovo.chiikawa.anim.format.BedrockGeoFile;
import com.dwinovo.chiikawa.client.anim.BedrockResourceLoader;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The animations the characters have, by the name of their files, the bones each of them drives and the bones of the
 * model it is played on, and the backlog of the ones they have not yet, as {@code pending_animations.txt} writes it:
 * what the tests that hold the code's animation names and the animators' files to one another read.
 */
public final class AnimationFiles {
    private static final Path ASSETS = Path.of("src", "main", "resources", "assets", Constants.MOD_ID);
    private static final Path ANIMATIONS = ASSETS.resolve(BedrockResourceLoader.ANIMATION_PATH_PREFIX);
    private static final Path MODELS = ASSETS.resolve(BedrockResourceLoader.MODEL_PATH_PREFIX);
    private static final Path PENDING = Path.of("src", "test", "resources", "pending_animations.txt");

    private AnimationFiles() {
    }

    /** @return the animations each character has, by the name of its file */
    public static Map<String, Set<String>> made() {
        Map<String, Set<String>> made = new TreeMap<>();
        animationFiles().forEach((character, animations) -> made.put(character, new TreeSet<>(animations.keySet())));
        return made;
    }

    /** @return the bones each animation of each character names, by the name of its file and then of the animation */
    public static Map<String, Map<String, Set<String>>> driven() {
        Map<String, Map<String, Set<String>>> driven = new TreeMap<>();
        animationFiles().forEach((character, animations) -> {
            Map<String, Set<String>> bones = new TreeMap<>();
            for (Map.Entry<String, JsonElement> animation : animations.entrySet()) {
                JsonObject named = animation.getValue().getAsJsonObject().getAsJsonObject("bones");
                bones.put(animation.getKey(), named == null ? new TreeSet<>() : new TreeSet<>(named.keySet()));
            }
            driven.put(character, bones);
        });
        return driven;
    }

    /**
     * @return the bones of the model a character's animations are played on, found as the renderer finds it: the model
     *         of the same name as the animation file, baked as the game bakes it, with the bones it looks names up in
     */
    public static Set<String> modelBones(String character) {
        Path file = MODELS.resolve(character + BedrockResourceLoader.JSON_EXTENSION);
        assertTrue(Files.isRegularFile(file), character + " has animations and no model at " + file);
        try (Reader reader = Files.newBufferedReader(file)) {
            return new TreeSet<>(ModelBaker.bake(new Gson().fromJson(reader, BedrockGeoFile.class)).boneIndex.keySet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return the model of a character, baked as the game bakes it */
    public static BakedModel bakedModel(String character) {
        Path file = MODELS.resolve(character + BedrockResourceLoader.JSON_EXTENSION);
        assertTrue(Files.isRegularFile(file), character + " has animations and no model at " + file);
        try (Reader reader = Files.newBufferedReader(file)) {
            return ModelBaker.bake(new Gson().fromJson(reader, BedrockGeoFile.class));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return the animations of a character's file, baked against its model as the game bakes them, by name */
    public static Map<String, BakedAnimation> bakedAnimations(String character) {
        Path file = ANIMATIONS.resolve(character + BedrockResourceLoader.JSON_EXTENSION);
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            return new TreeMap<>(AnimationBaker.bake(root, bakedModel(character)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return the backlog, as {@code character animation} for each line */
    public static Set<String> pending() {
        try {
            return Files.readAllLines(PENDING).stream().map(String::strip)
                .filter(line -> !line.isEmpty() && !line.startsWith("#")).collect(Collectors.toCollection(TreeSet::new));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return the {@code animations} object of each character's animation file, by the name of the file */
    private static Map<String, JsonObject> animationFiles() {
        assertTrue(Files.isDirectory(ANIMATIONS), "the scan runs from the common module, not from " + Path.of("").toAbsolutePath());
        try (Stream<Path> files = Files.list(ANIMATIONS)) {
            Map<String, JsonObject> read = new TreeMap<>();
            for (Path file : files.filter(path -> path.toString().endsWith(BedrockResourceLoader.JSON_EXTENSION)).toList()) {
                String name = file.getFileName().toString();
                String character = name.substring(0, name.length() - BedrockResourceLoader.JSON_EXTENSION.length());
                read.put(character, JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonObject("animations"));
            }
            return read;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
