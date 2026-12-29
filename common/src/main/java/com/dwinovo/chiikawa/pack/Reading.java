package com.dwinovo.chiikawa.pack;

import java.util.List;

/**
 * What came of reading one file.
 *
 * @param <T> what a file of this kind holds
 */
public sealed interface Reading<T> {
    /**
     * The file is used.
     *
     * @param value what it holds
     * @param warnings what is suspicious about it, each said of the file: "is for unknown capability x"
     */
    record Accepted<T>(T value, List<String> warnings) implements Reading<T> {
    }

    /**
     * The file is not used, and something is broken: reported as an error.
     *
     * @param why said after "is skipped, "
     */
    record Refused<T>(String why) implements Reading<T> {
    }

    /**
     * The file is not used because it is meant for nothing there is: reported as a warning.
     *
     * @param why said after "is skipped, "
     */
    record Ignored<T>(String why) implements Reading<T> {
    }

    static <T> Reading<T> accepted(T value) {
        return new Accepted<>(value, List.of());
    }

    static <T> Reading<T> refused(String why) {
        return new Refused<>(why);
    }

    static <T> Reading<T> ignored(String why) {
        return new Ignored<>(why);
    }
}
