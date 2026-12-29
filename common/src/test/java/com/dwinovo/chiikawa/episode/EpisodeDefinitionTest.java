package com.dwinovo.chiikawa.episode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.beat.Beat;
import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.pack.KindRead;
import com.dwinovo.chiikawa.task.FinishedSlip;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What an episode file may say, and what the game makes of it. */
class EpisodeDefinitionTest {
    private static final Identifier CLING = Identifier.fromNamespaceAndPath("chiikawa", "cling");
    private static final Identifier GREETING = Identifier.fromNamespaceAndPath("chiikawa", "crab_greeting");
    private static final Identifier WEEDING = Identifier.fromNamespaceAndPath("chiikawa", "weeding");

    private static final String MINIMAL = """
        { "trigger": { "type": "encounter", "lead": "a", "chance": 0.5, "notice_distance": 8 },
          "roles": { "a": { "cast": [ ["minecraft:fox"] ], "priority": 30 },
                     "b": { "cast": [ ["minecraft:pig"], ["minecraft:cow", "minecraft:sheep"] ], "priority": 80 } },
          "stages": [ { "until": { "type": "time", "ticks": 80 }, "roles": { "a": {}, "b": {} } } ],
          "max_ticks": 1200, "cooldown_ticks": 12000, "retry_ticks": 100 }""";

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aRoleGoesToTheEarliestEntryNamingThePet() {
        EpisodeRole role = parse(MINIMAL.replace("[\"minecraft:cow\", \"minecraft:sheep\"]",
            "[\"minecraft:cow\", \"minecraft:pig\"]")).role("b");

        assertEquals(OptionalInt.of(0), role.rank(type(EntityTypes.PIG)), "the first entry wins");
        assertEquals(OptionalInt.of(1), role.rank(type(EntityTypes.COW)));
        assertTrue(role.rank(type(EntityTypes.FOX)).isEmpty());
        assertTrue(role.bound(), "taken into the episode unless the file says not");
    }

    @Test
    void eachPetCarriesOnAsTheFirstEntryForItSays() {
        RoleAction action = parse(MINIMAL.replace("\"b\": {} } } ]", """
            "b": { "acting": [
                { "pets": [ "minecraft:pig" ], "pose": "clung_to", "begin": { "reaction": "hurt" } },
                { "begin": { "reaction": "confused", "voice": "cling" } } ] } } } ]"""))
            .stages().get(0).actionOf("b");

        assertEquals(Optional.of(PetReaction.HURT), action.actingOf(type(EntityTypes.PIG)).orElseThrow().begin()
            .orElseThrow().reaction());
        RoleAction.Acting anyone = action.actingOf(type(EntityTypes.COW)).orElseThrow();
        assertEquals(Optional.empty(), anyone.pose(), "a part may be only a face");
        assertEquals(Optional.of(VoiceMoment.CLING), anyone.begin().orElseThrow().voice());
    }

    @Test
    void aPartMayHaveABeatNowAndThenAndOneAtTheEnd() {
        RoleAction.Acting acting = parse(withActing("""
            { "pose": "sit",
              "now_and_then": { "every_ticks": { "type": "minecraft:uniform", "min_inclusive": 60, "max_inclusive": 160 },
                                "animation": "clap", "voice": "listen" },
              "end": { "reaction": "hurt", "voice": "turned_down" } }"""))
            .stages().get(0).actionOf("a").actingOf(type(EntityTypes.FOX)).orElseThrow();

        Beat.Recurring clapping = acting.nowAndThen().orElseThrow();
        assertEquals(Optional.of("clap"), clapping.beat().animation(), "a beat may be a move of its own");
        assertEquals(Optional.of(VoiceMoment.LISTEN), clapping.beat().voice());
        RandomSource random = RandomSource.create(1);
        for (int i = 0; i < 100; i++) {
            int wait = clapping.nextWait(random);
            assertTrue(wait >= 60 && wait <= 160, () -> "waited " + wait);
        }
        assertEquals(Optional.of(VoiceMoment.TURNED_DOWN), acting.end().orElseThrow().voice());
        assertTrue(acting.begin().isEmpty(), "a part need not do anything as it begins");
    }

    @Test
    void aBeatThatComesRoundEveryTickOrNeverIsRejected() {
        assertRejected(withActing("{ \"now_and_then\": { \"every_ticks\": 0, \"animation\": \"clap\" } }"));
        assertRejected(withActing("{ \"now_and_then\": { \"animation\": \"clap\" } }"));
        parse(withActing("{ \"now_and_then\": { \"every_ticks\": 100, \"animation\": \"clap\" } }"));
        assertRejected(withActing("{ \"begin\": { \"reaction\": \"sulk\" } }"));
    }

    @Test
    void whatIsHandedOverIsNamedByItemOrTag() {
        EpisodePart.HandOver handOver = (EpisodePart.HandOver) parse(withParts(
            "{ \"type\": \"hand_over\", \"item\": \"minecraft:cookie\", \"to\": \"b\" }")).partsOf("a").get(0);

        assertTrue(handOver.matches(new ItemStack(Items.COOKIE)));
        assertFalse(handOver.matches(new ItemStack(Items.BREAD)));
    }

    @Test
    void aSceneAboutJustFinishedWorkOnlyTakesAPartnerFreshOffThatSlip() {
        RoleCondition.JustFinished justWeeded = new RoleCondition.JustFinished(WEEDING, 2400);

        assertTrue(justWeeded.metBy(Optional.of(new FinishedSlip(WEEDING, 1000)), 3400));
        assertFalse(justWeeded.metBy(Optional.of(new FinishedSlip(WEEDING, 1000)), 3401), "too long ago");
        assertFalse(justWeeded.metBy(Optional.of(new FinishedSlip(Identifier.fromNamespaceAndPath("chiikawa",
            "street_performance"), 1000)), 1200), "another job");
        assertFalse(justWeeded.metBy(Optional.empty(), 1200), "never finished one");
    }

    @Test
    void aFileWhoseRolesAndStagesDoNotAgreeIsRejected() {
        assertRejected(MINIMAL.replace("\"lead\": \"a\"", "\"lead\": \"c\""));
        assertRejected(MINIMAL.replace("\"priority\": 30", "\"bound\": false"));
        assertRejected(MINIMAL.replace(", \"priority\": 80", ""));
        assertRejected(MINIMAL.replace("[ [\"minecraft:fox\"] ]", "[]"));
        assertRejected(MINIMAL.replace("\"chance\": 0.5", "\"chance\": 1.5"));
        assertRejected(MINIMAL.replace("\"b\": {} }", "\"c\": {} }"));
        assertRejected(MINIMAL.replace("\"a\": {},", "\"a\": { \"approach\": { \"to\": \"a\", \"distance\": 1 } },"));
        assertRejected(withParts("{ \"type\": \"hand_over\", \"item\": \"minecraft:cookie\", \"to\": \"a\" }"));
    }

    @Test
    void aRoleThatIsOnlyThereToBeSeenIsGivenNothingToDo() {
        String watched = MINIMAL.replace("\"priority\": 80", "\"bound\": false");

        assertRejected(watched);
        parse(watched.replace("\"a\": {}, \"b\": {}", "\"a\": {}"));
    }

    @Test
    void theLoaderSkipsWhatDoesNotParseAndWarnsAboutPetsThatDoNotExist() {
        KindRead<EpisodeDefinition> loaded = EpisodeDefinitions.KIND.read(Map.of(
            CLING, JsonParser.parseString(MINIMAL.replace("minecraft:fox", "chiikawa:nobody")),
            GREETING, JsonParser.parseString("{ \"roles\": {} }")));

        assertEquals(Set.of(CLING), loaded.values().keySet());
        assertEquals(1, loaded.errors().size(), loaded.errors()::toString);
        assertTrue(loaded.errors().get(0).contains(GREETING.toString()), loaded.errors()::toString);
        assertEquals(1, loaded.warnings().size(), loaded.warnings()::toString);
        assertTrue(loaded.warnings().get(0).contains("chiikawa:nobody"), loaded.warnings()::toString);
    }

    private static String withActing(String acting) {
        return MINIMAL.replace("\"a\": {},", "\"a\": { \"acting\": [ " + acting + " ] },");
    }

    private static String withParts(String part) {
        return MINIMAL.replace("\"a\": {},", "\"a\": { \"parts\": [ " + part + " ] },");
    }

    private static EpisodeDefinition parse(String json) {
        return EpisodeDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    private static void assertRejected(String json) {
        assertTrue(EpisodeDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).isError(), json);
    }

    private static Holder<EntityType<?>> type(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type);
    }
}
