package com.dwinovo.chiikawa.entity.brain.errand;

import com.dwinovo.chiikawa.data.ErrandFiles;
import com.dwinovo.chiikawa.entity.brain.errand.impl.AnswerWhistleErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.CheckResultsErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.DefendSelfErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.FleeErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.FollowOwnerErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.GiftOwnerErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.LookForKeepsakeErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.OfferGiftErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.PickUpItemErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.PlayRoleErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.ShopErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.SleepErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.StayErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.TakeExamErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.TakePhotoErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.TakeTaskErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.WanderErrand;
import com.dwinovo.chiikawa.entity.brain.errand.rest.RestSources;
import com.dwinovo.chiikawa.entity.brain.errand.rest.RestStore;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkErrand;
import com.dwinovo.chiikawa.pack.DataKind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.Brain;
import org.jetbrains.annotations.Nullable;

/**
 * Registry of every errand a pet can be on, by its id: the code errands, which are fixed, and the work errands the
 * loaded errand files make, see {@link WorkErrand}, which are replaced with those files, see {@link #KIND}, by a
 * reload. Generic errands are open to every pet, and so are the pastimes, which are works
 * whose cast says which pets do them; the other works are offered by a job, see {@link com.dwinovo.chiikawa.entity.job.JobWork}.
 *
 * <p>How much each matters is not decided here but by the errand's {@link ErrandSettings}: its
 * priority, which a pet gives way to only for a higher one, its score among the errands of its
 * priority, and the errands that must have nothing to do before it is started, such as the farmer's
 * strict order of harvest before plant before deliver. Work the pet's slip counts is raised by
 * {@code Decision.TASK_BONUS}, and a pet's personality weighs them all.
 */
public final class Errands {
    private static final Map<ResourceLocation, ErrandType<?, ?>> CODE = new LinkedHashMap<>();

    /** Errands every pet considers, whatever its capability. */
    private static final List<ErrandType<?, ?>> GENERIC = List.of(
        register(new FollowOwnerErrand()),
        register(new StayErrand()),
        register(new WanderErrand()),
        register(new PickUpItemErrand()),
        register(new TakeTaskErrand()),
        register(new ShopErrand()),
        register(new OfferGiftErrand()),
        register(new GiftOwnerErrand()),
        register(new PlayRoleErrand(ErrandIds.SOCIALIZE, true)),
        register(new PlayRoleErrand(ErrandIds.COOPERATE, false)),
        register(new TakeExamErrand()),
        register(new CheckResultsErrand()),
        register(new AnswerWhistleErrand()),
        register(new TakePhotoErrand()),
        register(new DefendSelfErrand()),
        register(new FleeErrand()),
        register(new SleepErrand()),
        register(new LookForKeepsakeErrand())
    );

    private static volatile Map<ResourceLocation, WorkErrand<?, ?>> works = Map.of();
    private static volatile List<ErrandType<?, ?>> pastimes = List.of();
    private static volatile List<ErrandType<?, ?>> all = List.copyOf(CODE.values());

    /**
     * Where the errand files are in a pack, how they are read and which are in force. A file that fails to read, or that
     * fails the checks the other files are needed for, is skipped, and its errand can no longer be started: an errand
     * with broken settings should do nothing, not take the world down with it.
     */
    public static final DataKind<ErrandFile> KIND = DataKind
        .serverData("errand", "pet_errand", ErrandFile.FORMAT)
        .check(ErrandFile::problems)
        .defaults(ErrandFiles::all)
        .build();

    static {
        KIND.slot().onReplace(Errands::makeWorks);
    }

    private Errands() {
    }

    /** @return the errand with this id: a code errand, or else the work errand a loaded file made */
    public static @Nullable ErrandType<?, ?> get(ResourceLocation id) {
        ErrandType<?, ?> code = CODE.get(id);
        return code != null ? code : works.get(id);
    }

    /** @return whether this id is one of the errands written in code, which no errand file can make a work of */
    public static boolean isCode(ResourceLocation id) {
        return CODE.containsKey(id);
    }

    /**
     * @return where the brain keeps this errand's rests: none, for an errand that is no more, as one a data pack
     *         reload took away from a pet that was on it
     */
    public static RestStore restsOf(Brain<?> brain, ResourceLocation id) {
        ErrandType<?, ?> type = get(id);
        return type == null ? RestStore.NONE : type.restStore().of(brain, id);
    }

    /** @return every errand: the code errands, the generic ones first, then the work errands */
    public static Collection<ErrandType<?, ?>> all() {
        return all;
    }

    /** @return the errands every pet considers */
    public static List<ErrandType<?, ?>> generic() {
        return GENERIC;
    }

    /**
     * @return the works the loaded errand files make that are pastimes, which every pet considers whatever its job: it is
     *         for the cast of each to say which pets do it, see {@link com.dwinovo.chiikawa.entity.brain.errand.pastime.Pastime}
     */
    public static List<ErrandType<?, ?>> pastimes() {
        return pastimes;
    }

    /** Makes the work errands of the files now in force, in place of those there were. */
    private static void makeWorks(SortedMap<ResourceLocation, ErrandFile> files) {
        Map<ResourceLocation, WorkErrand<?, ?>> made = new LinkedHashMap<>();
        files.forEach((id, file) -> {
            if (file.work().isPresent()) {
                made.put(id, (WorkErrand<?, ?>) file.errand(id));
            }
        });
        List<ErrandType<?, ?>> everyErrand = new ArrayList<>(CODE.values());
        everyErrand.addAll(made.values());
        all = List.copyOf(everyErrand);
        works = Map.copyOf(made);
        // In the order of their ids, since a map keeps none and the order settles a tie between errands that are otherwise equal.
        pastimes = made.values().stream().filter(work -> work.category() == ErrandCategory.PASTIME)
            .sorted(Comparator.comparing(work -> work.id().toString())).<ErrandType<?, ?>>map(work -> work).toList();
    }

    private static <E extends ErrandType<?, ?>> E register(E errand) {
        if (CODE.putIfAbsent(errand.id(), errand) != null) {
            throw new IllegalStateException("Duplicate errand " + errand.id());
        }
        errand.restSources().forEach(RestSources::register);
        return errand;
    }
}
