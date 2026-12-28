package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.beat.Beat;
import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.episode.EpisodeDefinition;
import com.dwinovo.chiikawa.episode.EpisodePart;
import com.dwinovo.chiikawa.episode.EpisodeRole;
import com.dwinovo.chiikawa.episode.EpisodeStage;
import com.dwinovo.chiikawa.episode.EpisodeTrigger;
import com.dwinovo.chiikawa.episode.RoleAction;
import com.dwinovo.chiikawa.episode.RoleCondition;
import com.dwinovo.chiikawa.episode.StageEnd;
import com.dwinovo.chiikawa.happening.HappeningFilter;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitTag;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The generated episodes (0.1.6 design, section 4), each as the characters get on in the series. Most are the little
 * scenes of two pets: one thinks of it on seeing the other, walks up, and both play their parts for a few seconds. One
 * is set off by something that happens to a pet: the praise ribbon.
 *
 * <p>Every character answers in its own way, which is why a role lists those who may play it one by one rather than as
 * "anyone", and why an acting entry may be for some of them only: Chiikawa cries when something is unpleasant, Usagi never
 * does, Rakko keeps a straight face, Kurimanju says nothing. What each says is left to its own {@code pet_voice} lines; an
 * episode only names the moment.
 *
 * <p>Chances are per look around, every two seconds, so they are small: a scene is something that happens now and then
 * between pets that happen to be idle together, and a pair does not play the same one again for a good while after.
 */
public final class EpisodeData {
    /** Momonga pesters someone, Chiikawa above all, clinging on and demanding praise. */
    public static final ResourceLocation CLING = id("cling");
    /** Furuhonya and a friend greet each other the crab way, face to face. */
    public static final ResourceLocation CRAB_GREETING = id("crab_greeting");
    /** Rakko treats Chiikawa or Hachiware to something to eat out of its own backpack. */
    public static final ResourceLocation TREAT = id("treat");
    /** Kurimanju brings a coffee to someone who has just finished weeding. */
    public static final ResourceLocation COFFEE = id("coffee");
    /** Anyone sits down by Hachiware busking, listens for a while and claps along. */
    public static final ResourceLocation LISTEN_TO_MUSIC = id("listen_to_music");

    /** Chiikawa gives the Hachiware that passed its weeding exam at grade 5 a cookie, and a praise ribbon. */
    public static final ResourceLocation PRAISE_RIBBON = id("praise_ribbon");

    /** The grade of the weeding licence that Chiikawa makes something of. */
    private static final int WEEDING_GRADE = 5;

    /** A listener claps every three to eight seconds: now and then, not in time. */
    private static final UniformInt CLAPS = UniformInt.of(60, 160);

    /** The priority of the pet that thinks of a scene: it fills idle time, under any errand or work. */
    private static final int LEAD = 30;
    /** The priority of a pet that has said yes to one: what needs doing does not take it away once it has. */
    private static final int ASKED = 80;

    /** A minute, more than walking over and playing any of these takes. */
    private static final int MAX_TICKS = 1200;
    /** A pet turned down, or that never got there, is not asked again for a few seconds. */
    private static final int RETRY_TICKS = 100;
    /** Time to get to a shop, which may be across the yard, and buy something. */
    private static final int SHOPPING_TICKS = 700;

    private EpisodeData() {
    }

    /** @return episodes by id */
    public static Map<ResourceLocation, EpisodeDefinition> all() {
        return Map.of(
            PRAISE_RIBBON, praiseRibbon(),
            // Momonga clings on and wants to be praised; the one clung to minds. Chiikawa, whom it has bitten more than
            // once, cries; the rest are put out each in its own way, and Rakko and Kurimanju hardly let it show. Nobody
            // praises it, so as it lets go it bursts into its fake tears and wants comforting instead.
            CLING, scene(encounter("clinger", 0.05F, 8.0),
                "clinger", role(LEAD, pets(InitEntity.MOMONGA_PET.get())),
                "clung_to", role(ASKED, pets(InitEntity.CHIIKAWA_PET.get()),
                    pets(InitEntity.HACHIWARE_PET.get(), InitEntity.USAGI_PET.get(), InitEntity.SHISA_PET.get(),
                        InitEntity.FURUHONYA_PET.get()),
                    pets(InitEntity.RAKKO_PET.get(), InitEntity.KURIMANJU_PET.get())),
                walk("clinger", "clung_to", 1, 300),
                play(80,
                    "clinger", acts(acting("cling").begin(beat(PetReaction.HAPPY, VoiceMoment.CLING))
                        .end(beat(PetReaction.HURT, VoiceMoment.TURNED_DOWN))),
                    "clung_to", acts(
                        acting("clung_to").of(InitEntity.CHIIKAWA_PET.get())
                            .begin(beat(PetReaction.HURT, VoiceMoment.CLUNG_TO)),
                        acting("clung_to").of(InitEntity.RAKKO_PET.get(), InitEntity.KURIMANJU_PET.get())
                            .begin(beat(null, VoiceMoment.CLUNG_TO)),
                        acting("clung_to").begin(beat(PetReaction.CONFUSED, VoiceMoment.CLUNG_TO)))),
                12000),
            // Furuhonya greets the friends who greet it back the crab way, Momonga first: the crab headband was
            // Momonga's present.
            CRAB_GREETING, scene(encounter("greeter", 0.05F, 10.0),
                "greeter", role(LEAD, pets(InitEntity.FURUHONYA_PET.get())),
                "friend", role(ASKED,
                    pets(InitEntity.MOMONGA_PET.get(), InitEntity.CHIIKAWA_PET.get(), InitEntity.HACHIWARE_PET.get())),
                walk("greeter", "friend", 2, 300),
                play(60,
                    "greeter", acts(acting("crab_greeting").begin(beat(PetReaction.HAPPY, VoiceMoment.CRAB_GREETING))),
                    "friend", acts(acting("crab_greeting").begin(beat(PetReaction.HAPPY, VoiceMoment.CRAB_GREETING)))),
                12000),
            // The big brother of the two with the least money: it hands something over without a word or a smile, and
            // they eat it on the spot, delighted.
            TREAT, scene(encounter("giver", 0.03F, 12.0),
                "giver", role(LEAD, pets(InitEntity.RAKKO_PET.get())),
                "treated", role(ASKED, pets(InitEntity.CHIIKAWA_PET.get(), InitEntity.HACHIWARE_PET.get())),
                walk("giver", "treated", 1, 400),
                play(80,
                    "giver", new RoleAction(Optional.empty(),
                        List.of(acting("hand_over").begin(beat(null, VoiceMoment.TREAT)).build()),
                        List.of(new EpisodePart.HandOver(
                            new ExtraCodecs.TagOrElementLocation(InitTag.PET_TREATS.location(), true), "treated", 0))),
                    "treated", new RoleAction(Optional.empty(),
                        List.of(acting("eat").begin(beat(PetReaction.HAPPY, VoiceMoment.TREATED)).build()),
                        List.of(new EpisodePart.Eat(40)))),
                24000),
            // As it did for Chiikawa after the weeding: a quiet coffee, and the one who gets it is keener for a while.
            // Chiikawa first, anyone else who weeds after.
            COFFEE, scene(encounter("giver", 0.25F, 12.0),
                "giver", role(LEAD, pets(InitEntity.KURIMANJU_PET.get())),
                "weeder", new EpisodeRole(
                    List.of(pets(InitEntity.CHIIKAWA_PET.get()),
                        pets(InitEntity.HACHIWARE_PET.get(), InitEntity.USAGI_PET.get(), InitEntity.SHISA_PET.get(),
                            InitEntity.MOMONGA_PET.get(), InitEntity.FURUHONYA_PET.get()),
                        pets(InitEntity.RAKKO_PET.get())),
                    List.of(new RoleCondition.JustFinished(PetTaskTypeData.WEEDING, 2400)), true, ASKED),
                walk("giver", "weeder", 1, 400),
                play(80,
                    "giver", acts(acting("hand_over")),
                    "weeder", new RoleAction(Optional.empty(),
                        List.of(
                            acting("drink").of(InitEntity.RAKKO_PET.get()).begin(beat(null, VoiceMoment.GIVEN_COFFEE)).build(),
                            acting("drink").begin(beat(PetReaction.HAPPY, VoiceMoment.GIVEN_COFFEE)).build()),
                        List.of(new EpisodePart.Eagerness(1200, true, 0)))),
                24000),
            // Hachiware plays on; whoever comes by sits down to listen and now and then claps along, with a word when it
            // has one. Rakko and Kurimanju listen without a fuss, and never clap. The busker is not taken into it: it only
            // has to go on playing. Music draws a crowd: an idle pet in earshot soon thinks of going over.
            LISTEN_TO_MUSIC, scene(encounter("listener", 0.6F, 12.0),
                "listener", role(LEAD, pets(InitEntity.CHIIKAWA_PET.get(), InitEntity.HACHIWARE_PET.get(),
                    InitEntity.USAGI_PET.get(), InitEntity.SHISA_PET.get(), InitEntity.MOMONGA_PET.get(),
                    InitEntity.FURUHONYA_PET.get(), InitEntity.RAKKO_PET.get(), InitEntity.KURIMANJU_PET.get())),
                "performer", new EpisodeRole(List.of(pets(InitEntity.HACHIWARE_PET.get())),
                    List.of(new RoleCondition.PlayingMusic()), false, 0),
                walk("listener", "performer", 3, 400),
                play(400,
                    "listener", acts(
                        acting("sit").of(InitEntity.RAKKO_PET.get(), InitEntity.KURIMANJU_PET.get())
                            .begin(beat(null, VoiceMoment.LISTEN)),
                        acting("sit").begin(beat(PetReaction.HAPPY, VoiceMoment.LISTEN))
                            .nowAndThen(new Beat.Recurring(CLAPS,
                                new Beat(Optional.of("clap"), Optional.empty(), Optional.of(VoiceMoment.LISTEN)))))),
                6000)
        );
    }

    /**
     * As Chiikawa did when Hachiware passed its weeding exam: it buys a cookie, brings it over, and the two have it
     * that Hachiware eats it and comes away with the ribbon. Only Chiikawa gives it, whoever either belongs to. The
     * Hachiware it happened to is taken up in it, with the priority of a pet that has said yes, so that it does not go
     * back to its weeds and leave Chiikawa with the cookie. A Hachiware passes that grade once, so it needs no rest.
     */
    private static EpisodeDefinition praiseRibbon() {
        Map<String, EpisodeRole> roles = new LinkedHashMap<>();
        roles.put("giver", role(ASKED, pets(InitEntity.CHIIKAWA_PET.get())));
        roles.put("receiver", role(ASKED, pets(InitEntity.HACHIWARE_PET.get())));
        Item cookie = Items.COOKIE;
        return new EpisodeDefinition(
            new EpisodeTrigger.OnHappening("receiver",
                new HappeningFilter.PassedExam(QualificationData.WEEDING, WEEDING_GRADE), 0.5F, 16.0),
            roles,
            List.of(
                new EpisodeStage(new StageEnd.AllDone(SHOPPING_TICKS), Map.of("giver",
                    new RoleAction(Optional.empty(), List.of(), List.of(new EpisodePart.Purchase(cookie, 2, 0))))),
                walk("giver", "receiver", 1, 400),
                play(80,
                    "giver", new RoleAction(Optional.empty(),
                        List.of(acting("hand_over").begin(beat(null, VoiceMoment.TREAT)).build()),
                        List.of(new EpisodePart.HandOver(
                            new ExtraCodecs.TagOrElementLocation(BuiltInRegistries.ITEM.getKey(cookie), false),
                            "receiver", 0))),
                    "receiver", new RoleAction(Optional.empty(),
                        List.of(acting("eat").begin(beat(PetReaction.HAPPY, VoiceMoment.TREATED)).build()),
                        List.of(new EpisodePart.Eat(40),
                            new EpisodePart.Reward(InitItems.PRAISE_RIBBON.get(), 40))))),
            MAX_TICKS, 0, 0);
    }

    /** Two roles and two stages: the lead walks up, and they play it out. */
    private static EpisodeDefinition scene(EpisodeTrigger trigger, String first, EpisodeRole firstRole, String second,
            EpisodeRole secondRole, EpisodeStage walk, EpisodeStage play, int cooldownTicks) {
        Map<String, EpisodeRole> roles = new LinkedHashMap<>();
        roles.put(first, firstRole);
        roles.put(second, secondRole);
        return new EpisodeDefinition(trigger, roles, List.of(walk, play), MAX_TICKS, cooldownTicks, RETRY_TICKS);
    }

    private static EpisodeTrigger encounter(String lead, float chance, double noticeDistance) {
        return new EpisodeTrigger.Encounter(lead, chance, noticeDistance);
    }

    @SafeVarargs
    private static EpisodeRole role(int priority, List<ExtraCodecs.TagOrElementLocation>... cast) {
        return new EpisodeRole(List.of(cast), List.of(), true, priority);
    }

    /** The stage in which one walks up to the other, which the other waits through. */
    private static EpisodeStage walk(String who, String to, int distance, int withinTicks) {
        return new EpisodeStage(new StageEnd.AllDone(withinTicks), Map.of(who,
            new RoleAction(Optional.of(new RoleAction.Approach(to, distance)), List.of(), List.of())));
    }

    private static EpisodeStage play(int ticks, String role, RoleAction action) {
        return new EpisodeStage(new StageEnd.Time(ticks), Map.of(role, action));
    }

    private static EpisodeStage play(int ticks, String first, RoleAction firstAction, String second, RoleAction secondAction) {
        return new EpisodeStage(new StageEnd.Time(ticks), Map.of(first, firstAction, second, secondAction));
    }

    private static RoleAction acts(Manner... acting) {
        return new RoleAction(Optional.empty(), Arrays.stream(acting).map(Manner::build).toList(), List.of());
    }

    /** A face and a line, without a move of its own. */
    private static Beat beat(PetReaction reaction, VoiceMoment voice) {
        return new Beat(Optional.empty(), Optional.ofNullable(reaction), Optional.ofNullable(voice));
    }

    private static Manner acting(String pose) {
        return new Manner(pose);
    }

    private static List<ExtraCodecs.TagOrElementLocation> pets(EntityType<?>... types) {
        return Arrays.stream(types)
            .map(type -> new ExtraCodecs.TagOrElementLocation(BuiltInRegistries.ENTITY_TYPE.getKey(type), false))
            .toList();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    /** One way of carrying on, said the way a stage direction is. */
    private static final class Manner {
        private final String pose;
        private Optional<List<ExtraCodecs.TagOrElementLocation>> pets = Optional.empty();
        private Optional<Beat> begin = Optional.empty();
        private Optional<Beat.Recurring> nowAndThen = Optional.empty();
        private Optional<Beat> end = Optional.empty();

        Manner(String pose) {
            this.pose = pose;
        }

        Manner of(EntityType<?>... types) {
            pets = Optional.of(EpisodeData.pets(types));
            return this;
        }

        Manner begin(Beat beat) {
            begin = Optional.of(beat);
            return this;
        }

        Manner nowAndThen(Beat.Recurring recurring) {
            nowAndThen = Optional.of(recurring);
            return this;
        }

        Manner end(Beat beat) {
            end = Optional.of(beat);
            return this;
        }

        RoleAction.Acting build() {
            return new RoleAction.Acting(pets, Optional.of(pose), begin, nowAndThen, end);
        }
    }
}
