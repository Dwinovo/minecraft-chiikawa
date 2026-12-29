package com.dwinovo.chiikawa.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.data.PetSpawnData;
import com.dwinovo.chiikawa.pack.KindRead;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PetSpawnTest {
    private static final ResourceKey<Biome> PLAINS = biome("plains");
    private static final ResourceKey<Biome> FOREST = biome("forest");
    private static final TagKey<Biome> IS_FOREST = TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_forest"));

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aPackNamesBiomesByIdOrByTagAndWritesSpawnersAsVanillaDoes() {
        PetSpawn spawn = parse("""
            { "biomes": [ "minecraft:plains", "#minecraft:is_forest" ],
              "spawners": [ { "type": "minecraft:pig", "weight": 5, "count": { "type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2 } } ] }""");

        assertTrue(spawn.covers(PLAINS, tag -> false), "named by id");
        assertTrue(spawn.covers(FOREST, IS_FOREST::equals), "named by tag");
        assertFalse(spawn.covers(biome("desert"), tag -> false));
        assertEquals(EntityTypes.PIG, spawn.spawners().get(0).value().type());
        assertEquals(2, spawn.spawners().get(0).value().count().maxInclusive());
    }

    @Test
    void wildPetsSpawnInTheConventionalTagsForPlainsSavannaDesertSwampAndSnow() {
        PetSpawn wild = new PetSpawn(PetSpawnData.biomes(), java.util.List.of());

        assertEquals(java.util.List.of("#c:is_plains", "#c:is_savanna", "#c:is_desert", "#c:is_swamp", "#c:is_snowy_plains"),
            wild.biomes().stream().map(entry -> (entry.tag() ? "#" : "") + entry.id()).toList());
        // A biome from a mod that is in the plains tag is a plains, and a forest is not.
        ResourceKey<Biome> moddedPlains = ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("examplemod", "meadow_flats"));
        TagKey<Biome> isPlains = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_plains"));
        assertTrue(wild.covers(moddedPlains, isPlains::equals), "a modded plains does not count");
        assertFalse(wild.covers(FOREST, tag -> tag.location().getNamespace().equals("c") && tag.location().getPath().equals("is_forest")),
            "a forest counts");
        assertFalse(wild.covers(PLAINS, tag -> false), "a plains is named by id, not by tag");
    }

    @Test
    void everyListNamingABiomeAddsItsSpawners() {
        PetSpawns.KIND.slot().replace(Map.of(
            id("a"), parse("""
                { "biomes": [ "minecraft:plains" ],
                  "spawners": [ { "type": "minecraft:pig", "weight": 5, "count": 1 } ] }"""),
            id("b"), parse("""
                { "biomes": [ "minecraft:plains", "minecraft:forest" ],
                  "spawners": [ { "type": "minecraft:cow", "weight": 5, "count": 1 } ] }""")));

        assertEquals(2, PetSpawns.in(PLAINS, tag -> false).size());
        assertEquals(1, PetSpawns.in(FOREST, tag -> false).size());
        assertEquals(0, PetSpawns.in(biome("desert"), tag -> false).size());
        PetSpawns.KIND.slot().replace(Map.of());
    }

    @Test
    void aBrokenFileIsSkippedAndTheRestStillSpawn() {
        KindRead<PetSpawn> loaded = PetSpawns.KIND.read(Map.of(
            id("good"), JsonParser.parseString("""
                { "biomes": [ "minecraft:plains" ],
                  "spawners": [ { "type": "minecraft:pig", "weight": 5, "count": 1 } ] }"""),
            id("backwards"), JsonParser.parseString("""
                { "biomes": [ "minecraft:plains" ],
                  "spawners": [ { "type": "minecraft:pig", "weight": 5, "count": { "type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 1 } } ] }""")));

        assertEquals(1, loaded.values().size());
        assertEquals(1, loaded.errors().size());
    }

    private static PetSpawn parse(String json) {
        return PetSpawn.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    private static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(path));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("chiikawa", path);
    }
}
