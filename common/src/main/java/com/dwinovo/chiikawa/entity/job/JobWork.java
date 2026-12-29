package com.dwinovo.chiikawa.entity.job;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.data.JobWorkData;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandFile;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandType;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.entity.brain.errand.view.PetView;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkErrand;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkTarget;
import com.dwinovo.chiikawa.init.InitRegistry;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.dwinovo.chiikawa.pack.Reading;
import com.dwinovo.chiikawa.platform.Services;
import com.dwinovo.chiikawa.utils.ModCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;

/**
 * The work of a job, loaded from {@code data/<namespace>/pet_job/<job>.json}, see {@link #KIND}: one file per
 * job, named by the job's id, so a pack can give a job other work.
 *
 * <p>Server-side only: a player's game is told what a pet is doing, not what it could be doing.
 *
 * @param work the errands the job adds to the ones every pet considers, in the order the pet weighs them, which
 *             settles a tie between errands that are otherwise equal
 * @param sight how the pet looks for the blocks its work is done to; a job whose work is done to blocks must have it
 */
public record JobWork(List<ResourceLocation> work, Optional<Sight> sight) {
    public static final Codec<JobWork> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ResourceLocation.CODEC.listOf().fieldOf("work").forGetter(JobWork::work),
        ModCodecs.strictOptionalField(Sight.CODEC, "sight").forGetter(JobWork::sight)
    ).apply(instance, JobWork::new));

    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<JobWork> KIND = kind(job -> Services.REGISTRY.containsKey(InitRegistry.PET_JOB_KEY, job));

    private static final Set<ResourceLocation> REPORTED = ConcurrentHashMap.newKeySet();

    static {
        KIND.slot().onReplace(work -> REPORTED.clear());
    }

    /**
     * A file that fails to parse, or that is named for no job, is skipped with a message, and its job offers the generic
     * errands alone: a job with broken work should do nothing, not take the world down with it. Errand ids that no errand
     * file was read for are only warned about. A job that lists work done to blocks must say how its pet looks for them,
     * see {@link Sight}, or it offers no work.
     *
     * @param knownJob whether there is a job of this id
     */
    public static DataKind<JobWork> kind(Predicate<ResourceLocation> knownJob) {
        return DataKind
            .serverData("job", "pet_job", FileFormat.of(CODEC)
                .gated((id, json) -> knownJob.test(id)
                    ? Optional.empty() : Optional.of(Reading.ignored("there is no such job")))
                .requiring((id, job, context) -> {
                    SortedMap<ResourceLocation, ErrandFile> errands = context.valuesOf(Errands.KIND);
                    boolean toBlocks = job.work().stream().map(errands::get).anyMatch(file -> file != null && file.doneToBlocks());
                    return toBlocks && job.sight().isEmpty()
                        ? Optional.of("it lists work done to blocks and has no sight") : Optional.empty();
                })
                .noting((id, job, context) -> job.work().stream()
                    .filter(errand -> !context.valuesOf(Errands.KIND).containsKey(errand))
                    .map(errand -> "names unknown errand " + errand)))
            .after(() -> Errands.KIND)
            .defaults(JobWorkData::all)
            .build();
    }

    /**
     * @param pet a pet
     * @return the errands the pet considers: those every pet does, then the pastimes every pet does, then those of its
     *         job's work; an errand the work names that nothing registers is left out, and said so once
     */
    public static List<ErrandType<?, ?>> errandsOf(AbstractPet pet) {
        List<ErrandType<?, ?>> errands = new ArrayList<>(Errands.generic());
        errands.addAll(Errands.pastimes());
        JobWork work = KIND.slot().all().get(pet.getCapabilityId());
        if (work != null) {
            for (ResourceLocation id : work.work) {
                ErrandType<?, ?> type = Errands.get(id);
                if (type != null) {
                    errands.add(type);
                } else if (REPORTED.add(id)) {
                    Constants.LOG.error("{}{} is left out of the work of {}, there is no such errand",
                        KIND.logPrefix(), id, pet.getCapabilityId());
                }
            }
        }
        return errands;
    }

    /**
     * Whether the pet is ready for the work its job does that counts this counter, see
     * {@link com.dwinovo.chiikawa.entity.brain.errand.work.WorkAction#readyFor}: the one answer to whether a slip of that
     * counter is worth the pet taking. A counter no work of the job counts, such as a hunting slip's, asks nothing of the
     * pet. Pure.
     *
     * @param pet a pet
     * @param view what the pet perceives
     * @param counter the work counter of a slip
     */
    public static boolean readyFor(AbstractPet pet, PetView view, ResourceLocation counter) {
        List<WorkErrand<?, ?>> counting = errandsOf(pet).stream()
            .filter(WorkErrand.class::isInstance).<WorkErrand<?, ?>>map(WorkErrand.class::cast)
            .filter(work -> work.counts(counter))
            .toList();
        return counting.isEmpty() || counting.stream().anyMatch(work -> work.readyFor(view));
    }

    /** @return whether the pet's job has work that is done to a target of this kind */
    public static boolean hasWorkTo(AbstractPet pet, WorkTarget.Kind kind) {
        return errandsOf(pet).stream().anyMatch(errand -> errand instanceof WorkErrand<?, ?> work && work.takes(kind));
    }

    /** @return how the pet looks for the blocks its job's work is done to, if its job says */
    public static Optional<Sight> sightOf(AbstractPet pet) {
        return KIND.slot().get(pet.getCapabilityId()).flatMap(JobWork::sight);
    }
}
