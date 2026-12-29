package com.dwinovo.chiikawa.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.Test;

/** What a pack author sees of how packs are read, whatever the kind of data. */
class KindSetTest {
    private static final ResourceLocation A = id("a");
    private static final ResourceLocation B = id("b");

    @Test
    void aBrokenFileIsSkippedAndTheRestLoad() {
        KindRead<Integer> read = numbers("number").build().read(Map.of(A, json("1"), B, json("\"one\"")));

        assertEquals(Map.of(A, 1), read.values());
        assertEquals(1, read.errors().size());
        assertTrue(read.errors().get(0).contains(B.toString()), read.errors()::toString);
    }

    @Test
    void aMissingOrBrokenOneFileGivesNothingOrTheFallback() {
        DataKind<Integer> optional = numbers("optional").oneFile(A, "nothing happens").build();
        DataKind<Integer> fallback = numbers("fallback").oneFile(A, "it is zero", 0).build();

        for (Map<ResourceLocation, JsonElement> files : List.of(Map.<ResourceLocation, JsonElement>of(),
                Map.of(A, json("\"one\"")), Map.of(B, json("1")))) {
            assertEquals(Map.of(), optional.read(files).values(), files::toString);
            assertEquals(Map.of(A, 0), fallback.read(files).values(), files::toString);
            assertTrue(optional.read(files).errors().stream().anyMatch(line -> line.contains("nothing happens")),
                files::toString);
        }
        assertEquals(1, optional.read(Map.of(B, json("1"))).warnings().size(), "a file of another name is pointed out");
    }

    @Test
    void aKindReadAfterAnotherSeesWhatThisReloadRead() {
        DataKind<Integer> first = numbers("first").build();
        DataKind<Integer> second = DataKind.serverData("second", "second", FileFormat.of(Codec.INT)
                .requiring((file, value, context) -> context.valuesOf(first).containsKey(file)
                    ? Optional.empty() : Optional.of("the first kind has no " + file)))
            .after(() -> first).defaults(Map::of).build();
        first.slot().replace(Map.of(B, 9));

        // Listed the wrong way round: the order they are read in is the kinds' own.
        PackRead read = KindSet.of(PackType.SERVER_DATA, List.of(second, first)).read(Map.of(
            first, Map.of(A, json("1")),
            second, Map.of(A, json("2"), B, json("3"))));

        assertEquals(Map.of(A, 2), read.of(second).values());
    }

    @Test
    void kindsThatComeAfterEachOtherInACircleFailAtOnce() {
        AtomicReference<DataKind<Integer>> later = new AtomicReference<>();
        DataKind<Integer> first = numbers("first").after(later::get).build();
        later.set(numbers("second").after(() -> first).build());

        assertThrows(IllegalStateException.class,
            () -> KindSet.of(PackType.SERVER_DATA, List.of(first, later.get())));
    }

    private static DataKind.Builder<Integer> numbers(String name) {
        return DataKind.serverData(name, name, FileFormat.of(Codec.INT)).defaults(Map::of);
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("chiikawa", path);
    }
}
