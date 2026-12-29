package com.dwinovo.chiikawa.pack;

import com.dwinovo.chiikawa.Constants;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;

/**
 * How one file of a kind is read and written: the one definition both the reload and datagen go by. Start from a codec
 * and add what the kind asks of a file on top.
 *
 * @param <T> what a file holds
 */
public interface FileFormat<T> {
    Reading<T> read(ResourceLocation id, JsonElement json, ReadContext context);

    /** @return the file that reads back as this value, for datagen */
    JsonElement write(ResourceLocation id, T value);

    /** Every file is read and written by one codec. */
    static <T> FileFormat<T> of(Codec<T> codec) {
        return chosen((id, json) -> codec, (id, value) -> codec);
    }

    /**
     * Files of one kind that are not all of one shape.
     *
     * @param forReading the codec for a file, told by its id or by what is in it
     * @param forWriting the codec for a value datagen writes
     */
    static <T> FileFormat<T> chosen(BiFunction<ResourceLocation, JsonElement, Codec<T>> forReading,
            BiFunction<ResourceLocation, T, Codec<T>> forWriting) {
        return new FileFormat<>() {
            @Override
            public Reading<T> read(ResourceLocation id, JsonElement json, ReadContext context) {
                DataResult<T> parsed = forReading.apply(id, json).parse(JsonOps.INSTANCE, json);
                return parsed.result().map(Reading::accepted)
                    .orElseGet(() -> Reading.refused("failed to parse: " + parsed.error().orElseThrow().message()));
            }

            @Override
            public JsonElement write(ResourceLocation id, T value) {
                return forWriting.apply(id, value).encodeStart(JsonOps.INSTANCE, value).getOrThrow(false, Constants.LOG::error);
            }
        };
    }

    /**
     * @param gate asked before a file is decoded: a reading to give instead of decoding it, or nothing to go on
     * @return this format, behind that gate
     */
    default FileFormat<T> gated(BiFunction<ResourceLocation, JsonElement, Optional<Reading<T>>> gate) {
        FileFormat<T> inner = this;
        return new FileFormat<>() {
            @Override
            public Reading<T> read(ResourceLocation id, JsonElement json, ReadContext context) {
                return gate.apply(id, json).orElseGet(() -> inner.read(id, json, context));
            }

            @Override
            public JsonElement write(ResourceLocation id, T value) {
                return inner.write(id, value);
            }
        };
    }

    /**
     * @param check what is wrong with a decoded value, if anything: a value with a problem is refused
     * @return this format with that check
     */
    default FileFormat<T> requiring(ValueCheck<T> check) {
        return after((id, accepted, context) -> check.problem(id, accepted.value(), context)
            .<Reading<T>>map(Reading::refused).orElse(accepted));
    }

    /**
     * @param notes what is suspicious about a decoded value: the value is used, and each note is a warning
     * @return this format with those notes
     */
    default FileFormat<T> noting(ValueNotes<T> notes) {
        return after((id, accepted, context) -> {
            List<String> warnings = new ArrayList<>(accepted.warnings());
            notes.notes(id, accepted.value(), context).forEach(warnings::add);
            return new Reading.Accepted<>(accepted.value(), warnings);
        });
    }

    private FileFormat<T> after(AcceptedStep<T> step) {
        FileFormat<T> inner = this;
        return new FileFormat<>() {
            @Override
            public Reading<T> read(ResourceLocation id, JsonElement json, ReadContext context) {
                Reading<T> reading = inner.read(id, json, context);
                return reading instanceof Reading.Accepted<T> accepted ? step.apply(id, accepted, context) : reading;
            }

            @Override
            public JsonElement write(ResourceLocation id, T value) {
                return inner.write(id, value);
            }
        };
    }

    /** See {@link #requiring}. */
    @FunctionalInterface
    interface ValueCheck<T> {
        Optional<String> problem(ResourceLocation id, T value, ReadContext context);
    }

    /** See {@link #noting}. */
    @FunctionalInterface
    interface ValueNotes<T> {
        Stream<String> notes(ResourceLocation id, T value, ReadContext context);
    }
}
