package com.dwinovo.chiikawa.entity.brain;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.camera.PhotoResults;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.PetDirective;
import com.dwinovo.chiikawa.entity.brain.constraint.PetConstraints;
import com.dwinovo.chiikawa.entity.brain.constraint.PetOwnership;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandCategory;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandSettings;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandType;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandView;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.entity.brain.errand.Outcome;
import com.dwinovo.chiikawa.entity.brain.errand.decide.Continuation;
import com.dwinovo.chiikawa.entity.brain.errand.decide.Decision;
import com.dwinovo.chiikawa.entity.brain.errand.decide.DecisionLog;
import com.dwinovo.chiikawa.entity.brain.errand.decide.DecisionTrace;
import com.dwinovo.chiikawa.entity.brain.errand.decide.Permits;
import com.dwinovo.chiikawa.entity.brain.errand.decide.WhyNot;
import com.dwinovo.chiikawa.entity.brain.errand.impl.CheckResultsErrand;
import com.dwinovo.chiikawa.entity.brain.errand.impl.TakeExamErrand;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Cue;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Inbox;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.dwinovo.chiikawa.entity.brain.errand.remark.Remarks;
import com.dwinovo.chiikawa.entity.brain.errand.rest.RestContext;
import com.dwinovo.chiikawa.entity.brain.errand.rest.RestLedger;
import com.dwinovo.chiikawa.entity.brain.errand.run.Executor;
import com.dwinovo.chiikawa.entity.brain.errand.run.Handle;
import com.dwinovo.chiikawa.entity.brain.errand.run.Running;
import com.dwinovo.chiikawa.entity.brain.errand.run.StepTag;
import com.dwinovo.chiikawa.entity.brain.errand.step.LiveHandle;
import com.dwinovo.chiikawa.entity.brain.errand.view.DayPhase;
import com.dwinovo.chiikawa.entity.brain.errand.view.LivePetView;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkActions;
import com.dwinovo.chiikawa.entity.brain.errand.work.WorkErrand;
import com.dwinovo.chiikawa.entity.job.JobWork;
import com.dwinovo.chiikawa.episode.Casting;
import com.dwinovo.chiikawa.episode.Episode;
import com.dwinovo.chiikawa.episode.EpisodeSeat;
import com.dwinovo.chiikawa.episode.Episodes;
import com.dwinovo.chiikawa.gifting.GiftingSettings;
import com.dwinovo.chiikawa.gifting.Presents;
import com.dwinovo.chiikawa.qualification.ExamStage;
import com.dwinovo.chiikawa.qualification.PetExams;
import com.dwinovo.chiikawa.task.SlipWages;
import com.dwinovo.chiikawa.voice.PetSpeech;
import com.dwinovo.chiikawa.voice.VoiceMoment;
import com.dwinovo.chiikawa.whistle.WhistleHeard;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * What decides what one pet does, and the only thing that does: it listens to what the pet is told,
 * decides what to do about it, and has the {@link Executor} do it. One for each pet, made with it.
 *
 * <p>Every {@link #DECISION_INTERVAL} ticks (staggered by entity id), right after the pet is told
 * something that may change its mind, or whenever it is on no errand, it ends the errand it is on if
 * its capability no longer offers it, its directive no longer permits it, it no longer wants to go on
 * or what it heads for is out of the leash (the pet itself, for an errand that heads nowhere), then looks
 * at the generic errands plus those of its capability. A pet goes on with what it is doing unless an errand of a strictly higher priority can
 * start; otherwise it starts the best of the highest priority there is. How much each matters is
 * data, see {@link ErrandSettings}.
 *
 * <p>Runs before the brain ticks, so that the walk and the gaze it sets are carried out by the sinks
 * in the same tick. An errand that ends done is followed by the next in the same tick; one that is cut short or
 * gives up is followed at the pet's next.
 *
 * <p>What a pet is told is handled in two halves, because the inbox is lost with the pet when it is
 * removed from the world, a chunk unloading included. The first half is {@link #keep}, run as the pet is
 * told, on the server thread: whatever the message makes durable, what is saved with the pet or the world,
 * is written there and then, and only there. A rest is saved with the pet, so the rest a message makes the
 * pet take is part of that half. The second half is {@link #handle}, run when the pet reads its inbox at its
 * next tick: what concerns deciding and the errand under way, a step's ending, a nudge. A message with a
 * first half is a {@link Message.Durable} one, and is queued for the second as {@link Message.Settled}.
 *
 * <p>The owner's whistled order is waited for by the inbox, which delivers it when the pet's wait of its own is over, and
 * taken by the mind as an owner's order; the whistle a wild pet hears is the mind's to note, as the one thing that writes
 * it. Being taken somewhere without walking there ends what the pet was doing and clears where it was heading.
 *
 * <p>Being asked to take a role in an episode is answered by the mind and not by an errand, since only the mind knows what the
 * pet is doing, and its priority, at the moment it is asked: see {@link Casting#saysYes}. The mind holds the pet's place in the
 * episode until that is over, saved with the pet; having said yes, the pet decides again at once and plays the role as the
 * errand {@code cooperate}.
 */
public final class PetMind {
    public static final int DECISION_INTERVAL = 10;

    /**
     * A look at the pet's mind that changes nothing in it and draws nothing from its random.
     *
     * @param running the errand the pet is on
     * @param gameTime the current game time
     * @param phase the part of the day
     * @param trace how each errand fared in a decision made now, if the pet were on none; the errands of
     *              every priority are in it, not only those down to the first that could start
     */
    public record Look(Optional<Running> running, long gameTime, DayPhase phase, DecisionTrace trace) {
    }

    private final AbstractPet pet;
    private final Inbox inbox = new Inbox();
    /** The pet's place in an episode, taken or said yes to; saved with the pet. */
    @Nullable
    private EpisodeSeat seat;
    private final DecisionLog log = new DecisionLog();
    private final RestLedger rests;
    private final Handle handle;
    private final Executor executor;
    private final ErrandView errands;
    /**
     * Why the pet is not at work, as its last decision found; not saved. The one account its remarks and its screen are
     * made from, written by {@link #decide} alone.
     */
    private Optional<WhyNot> whyNot = Optional.empty();
    /** Set when the pet has been told something that may change its mind, until it next decides. */
    private boolean decideNow;

    /** @param pet the pet, which shows what the mind derives: see {@code AbstractPet#intent} */
    public PetMind(AbstractPet pet) {
        this.pet = pet;
        this.rests = new RestLedger(
            errand -> Errands.restsOf(pet.getBrain(), errand),
            errand -> Optional.ofNullable(ErrandSettings.all().get(errand)),
            Constants.LOG::error,
            () -> PetConstraints.pastimesOf(pet));
        this.handle = new LiveHandle(pet);
        this.executor = new Executor(handle, pet, rests, log);
        this.errands = ErrandView.of(executor, this::seat);
    }

    /**
     * Tells a pet something. The only way in from outside: what the message makes durable is applied now,
     * which is why this is for the server thread, and the rest is read at the pet's next tick. A no-op on
     * a client, and on a pet whose mind is off it waits in the inbox, which holds the latest few.
     *
     * @throws IllegalStateException for a message with something to keep, told from another thread
     */
    public static void post(AbstractPet pet, Message message) {
        if (pet.level().isClientSide()) {
            return;
        }
        PetMind mind = pet.getMind();
        long now = pet.level().getGameTime();
        Message queued = message instanceof Message.Durable durable ? mind.keep(durable) : message;
        mind.inbox.post(queued, mind.dueAt(queued, now));
    }

    /**
     * @return when the pet reads what it is told: at once, but for the owner's whistled order, which waits for a part of the
     *         longest wait that is the pet's own, so that a yard of pets does not move as one
     */
    private long dueAt(Message message, long now) {
        return message instanceof Message.WhistleOrder whistled ? now + pet.getRandom().nextInt(whistled.maxDelay() + 1) : now;
    }

    /**
     * Has a pet do something at once and in passing, which is not queued and moves nothing of its body: a pet
     * whose own mind is off does it too. A no-op on a client.
     */
    public static void cue(AbstractPet pet, Cue cue) {
        if (!pet.level().isClientSide()) {
            pet.getMind().apply(cue);
        }
    }

    /**
     * A step of the errand the pet is on reports how it is faring: the pet rests the errand as its settings say
     * for the report, at once. For the executor's steps alone, through their handle.
     */
    public void report(String report) {
        executor.running().ifPresent(running -> rests.afterReport(running.errand(), report,
            RestContext.of(running.plan()), pet.level().getGameTime()));
    }

    /**
     * Tells how an errand fared that is not the one the pet is on, or may be on none: the pet rests the errand as its
     * settings say for the report, at once. For what is done to the pet with its errand not at it, such as a present
     * the owner took from its paws, see {@code Presents}.
     */
    public void report(ResourceLocation errand, String report) {
        rests.afterReport(errand, report, RestContext.NONE, pet.level().getGameTime());
    }

    /**
     * Tells the pet it has just been born, which is once, by the game's own spawning: it rests each errand whose settings ask
     * it to at birth, see {@link ErrandSettings.Rests#born}, so that it does not set off on every errand the moment it is there.
     * Not for a pet that is loaded, tamed or brought back.
     *
     * @param random where the length of each rest is drawn
     */
    public void born(RandomSource random) {
        long now = pet.level().getGameTime();
        ErrandSettings.all().keySet().forEach(errand -> rests.afterBirth(errand, random, now));
    }

    /** Has the pet decide again at its next tick instead of waiting for its turn. */
    public static void nudge(AbstractPet pet, String cause) {
        post(pet, new Message.Nudge(cause));
    }

    /** @return what the pet is doing, as the systems around it may ask */
    public ErrandView errands() {
        return errands;
    }

    /** @return why the pet is not at work, as its last decision found; nothing while it is at work or has none to do */
    public Optional<WhyNot> whyNot() {
        return whyNot;
    }

    /** @return the pet's most recent errands and what became of them */
    public DecisionLog log() {
        return log;
    }

    /** Takes the pet's place in an episode. */
    public void takeSeat(EpisodeSeat taken) {
        seat = taken;
    }

    /** @return the pet's place in an episode, while that is under way */
    private Optional<EpisodeSeat> seat() {
        return Optional.ofNullable(seat).filter(held -> pet.level() instanceof ServerLevel level
            && Episodes.of(level).running(held.episode())
                .filter(episode -> episode.casts(held.role(), pet.getUUID())).isPresent());
    }

    /** Writes what of the mind is saved with the pet. */
    public void save(CompoundTag tag) {
        if (seat != null) {
            tag.put("Episode", seat.save());
        }
    }

    /** Reads what {@link #save} wrote. */
    public void load(CompoundTag tag) {
        seat = tag.contains("Episode", Tag.TAG_COMPOUND) ? EpisodeSeat.load(tag.getCompound("Episode")) : null;
    }

    /**
     * A place in an episode that is over is let go of; one that a loaded pet holds in an episode under way is taken again,
     * which the episode waits for.
     */
    private void keepSeat(ServerLevel level) {
        if (seat != null) {
            seat().ifPresentOrElse(held -> Episodes.of(level).running(held.episode()).ifPresent(e -> e.rejoined(held.role())),
                () -> seat = null);
        }
    }

    /** Forgets what the pet was told and its place in an episode, as when it is removed from the world. */
    public void remove() {
        inbox.clear();
        seat = null;
        whyNot = Optional.empty();
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        keepSeat(level);
        for (Message message : inbox.drain(now)) {
            handle(message, now);
        }
        boolean idle = executor.running().isEmpty();
        boolean due = decideNow || (now + pet.getId()) % DECISION_INTERVAL == 0;
        if (idle || (due && executor.interruptible())) {
            String trigger = idle ? "no_errand" : decideNow ? "told" : "periodic";
            decideNow = false;
            decide(now, trigger);
        }
        executor.tick(now);
        if ((now + pet.getId()) % Remarks.INTERVAL == 0 && !asleep()) {
            Remarks.tick(pet, executor.aside(), whyNot);
        }
        if (executor.running().isEmpty() && endedDoneIn(now)) {
            // An errand that did what it set out to hands over to the next in the tick it ends, so that a pet that goes
            // from one short errand to the next, such as one habit to another, is never on none for a tick: the player
            // is told what it is doing, and the checks that ask are answered, in every tick.
            decide(now, "done");
        }
    }

    /** @return whether the pet is lying asleep, in which it makes no remarks */
    private boolean asleep() {
        return atStepTagged(StepTag.SLEEPING);
    }

    /**
     * @return whether the pet is waiting to be praised, which a click from its owner, or a friend of theirs, does: see
     *         {@code PetInteractHandler}. Worked out where the steps run, which is the server alone, so a client's pet is never
     *         asking.
     */
    public boolean asking() {
        return atStepTagged(StepTag.ASKING);
    }

    /** @return whether the step the pet is at makes this of it */
    private boolean atStepTagged(StepTag tag) {
        return executor.running().filter(running -> running.tags().contains(tag)).isPresent();
    }

    private boolean endedDoneIn(long now) {
        return log.lastEnded().filter(ended -> ended.gameTime() == now && ended.outcome() instanceof Outcome.Done).isPresent();
    }

    /** @return how each errand would fare now, without changing anything */
    public Look look(ServerLevel level) {
        LivePetView view = LivePetView.of(pet);
        DecisionTrace trace = new DecisionTrace();
        Decision.decide(JobWork.errandsOf(pet), view, permits(view), rests, Integer.MIN_VALUE, null, level.getGameTime(), trace);
        return new Look(executor.running(), level.getGameTime(), view.phase(), trace);
    }

    /**
     * Whoever is photographed turns to the camera, if it is not looking at something of its own, strikes a pose and says
     * something; whoever has been paid shows it.
     */
    private void apply(Cue cue) {
        switch (cue) {
            case Cue.Pose pose -> {
                if (pet.level() instanceof ServerLevel level && level.getEntity(pose.photographer()) instanceof LivingEntity photographer) {
                    executor.glance(photographer, pose.lookTicks());
                }
                handle.gesture(pose.gesture());
                handle.say(pose.line());
            }
            case Cue.Paid paid -> SlipWages.rejoice(pet);
        }
    }

    private void handle(Message message, long now) {
        switch (message) {
            case Message.Nudge nudge -> decideNow = true;
            case Message.DirectiveChanged changed -> decideNow = true;
            case Message.RulesChanged changed -> decideNow = true;
            case Message.CapabilityChanged changed -> decideNow = true;
            case Message.Hurt hurt -> decideNow = true;
            case Message.Moved moved -> {
                // Where it was heading and what it was looking at are not where it is now, whatever it was doing.
                handle.stopWalking();
                handle.clearLook();
                executor.requestEnd(Outcome.interrupted("moved"));
                decideNow = true;
            }
            case Message.WhistleOrder whistled -> obey(whistled.order());
            case Message.WhistleHeard heard -> listen(heard, now);
            case Message.RoleCall call -> answer(call, now);
            case Message.Settled settled -> settled(settled, now);
            case Message.Durable durable -> throw new IllegalStateException(durable + " was queued without being kept");
            default -> executor.deliver(message, now);
        }
    }

    /**
     * Takes the order the owner whistled, now that the pet's wait is over, as the owner could have told it, and shows it is
     * glad to be called to heel. A pet that has been let go of since the blow has no order left to take.
     */
    private void obey(PetDirective order) {
        if (!(PetOwnership.of(pet) instanceof PetOwnership.Owned)) {
            return;
        }
        pet.setPetDirective(order);
        if (order == PetDirective.FOLLOW) {
            handle.reaction(PetReaction.HAPPY);
            handle.say(VoiceMoment.WHISTLE);
        }
        // As it is when the owner tells it, only without waiting for the notice of it to be read a tick later.
        decideNow = true;
    }

    /** Takes note of a whistle that has caught the pet's curiosity, if it is still going to be curious by the time it is read. */
    private void listen(Message.WhistleHeard heard, long now) {
        if (heard.until() > now) {
            pet.getBrain().setMemoryWithExpiry(WhistleHeard.type(), new WhistleHeard(heard.where(), heard.from()),
                heard.until() - now);
            decideNow = true;
        }
    }

    /** Takes the place the pet has in an episode it was not asked into, while that is under way. */
    private void place(Message.RoleGiven given) {
        if (pet.level() instanceof ServerLevel level && Episodes.of(level).running(given.episode())
                .filter(episode -> episode.casts(given.role(), pet.getUUID())).isPresent()) {
            takeSeat(new EpisodeSeat(given.episode(), given.role()));
        }
    }

    /** Answers being asked to take a role in an episode, and then decides what to do about having said yes. */
    private void answer(Message.RoleCall call, long now) {
        if (!(pet.level() instanceof ServerLevel level)) {
            return;
        }
        Episodes episodes = Episodes.of(level);
        Episode episode = episodes.running(call.episode()).filter(found -> found.casts(call.role(), pet.getUUID()))
            .orElse(null);
        if (episode == null) {
            return;
        }
        boolean accepted = Casting.saysYes(PetConstraints.allows(pet, PetOwnership.of(pet), ErrandCategory.SOCIAL),
            episodes.cooling(episode.definitionId(), pet.getUUID(), call.from(), now), seat().isPresent(),
            call.askPriority(), errands.priority());
        if (accepted) {
            takeSeat(new EpisodeSeat(episode.id(), call.role()));
            decideNow = true;
        }
        episode.answer(level, call.role(), accepted);
    }

    /**
     * The first half of what a pet is told that has something to keep: applies what it makes durable, the rests
     * it makes the pet take and the changes to its licences included, on the server thread, and leaves what is
     * left of it to do at the pet's next tick.
     */
    private Message.Settled keep(Message.Durable message) {
        MinecraftServer server = pet.level().getServer();
        if (server != null && !server.isSameThread()) {
            throw new IllegalStateException("Told " + message + " from another thread; hop onto the server's with execute first");
        }
        long now = pet.level().getGameTime();
        Message.Durable kept = switch (message) {
            case Message.PhotoResult result -> {
                rests.afterReport(ErrandIds.TAKE_PHOTO, PhotoResults.received(pet, result), RestContext.of(result.camera()), now);
                yield result;
            }
            case Message.ExamCalledOff calledOff -> {
                PetExams.excuse(pet, calledOff.id());
                yield calledOff;
            }
            // A pet on its way to hear them at the desk hears them there, once it has read what is on it.
            case Message.ResultsDue due -> new Message.ResultsDue(due.id(),
                visitingResultsOf(due.id()) ? Optional.empty() : PetExams.grant(pet, due.id()));
            case Message.SlipCompleted completed -> {
                SlipWages.pay(pet, completed.task());
                yield completed;
            }
            case Message.Occasion occasion -> {
                thinkOfPresent(occasion, now);
                yield occasion;
            }
            case Message.GiftClaimed claimed -> {
                if (pet.level().getPlayerByUUID(claimed.player()) instanceof Player owner && pet.isOwnedBy(owner)) {
                    Presents.give(pet, owner, Presents.How.HAND);
                }
                yield claimed;
            }
            case Message.Undo undo -> {
                undo.entry().undo(pet, undo.drop());
                yield undo;
            }
            case Message.RoleGiven given -> {
                place(given);
                yield given;
            }
        };
        return new Message.Settled(kept);
    }

    /** The second half of what a pet is told that has something to keep. */
    private void settled(Message.Settled settled, long now) {
        switch (settled.message()) {
            // The photo errand may be holding the pose for it, and puts the camera away.
            case Message.PhotoResult result -> executor.deliver(result, now);
            case Message.ExamCalledOff calledOff -> {
                PetExams.tellCalledOff(pet, calledOff.id(), calledOff.reason());
                // A pet at the paper of an exam that is off gets up from it.
                errands.running().map(Running::plan)
                    .filter(plan -> plan instanceof TakeExamErrand.Sitting sitting && sitting.qualification().equals(calledOff.id()))
                    .ifPresent(plan -> executor.requestEnd(Outcome.interrupted("called_off")));
                decideNow = true;
            }
            case Message.ResultsDue due -> {
                due.heard().ifPresent(result -> PetExams.show(pet, due.id(), result));
                decideNow = true;
            }
            // Paid, it can go for another slip.
            case Message.SlipCompleted completed -> decideNow = true;
            // Whether it has a present in mind now is for its next decision to find out.
            case Message.Occasion occasion -> {
            }
            // Its paws are empty now, and the errand that was bringing the present finds so when it decides again.
            case Message.GiftClaimed claimed -> decideNow = true;
            // What is put back changes nothing the pet has to think about at once.
            case Message.Undo undo -> {
            }
            case Message.RoleGiven given -> decideNow = true;
        }
    }

    /**
     * An occasion may put a present in the pet's mind: not if the owner's directive does not let it give one, see
     * {@code GiftOccasion}, nor if it has one in mind already or would be resting from giving one when it is ready to; and
     * then by the chance the settings give the occasion, drawn from the pet's own random.
     */
    private void thinkOfPresent(Message.Occasion occasion, long now) {
        if (PetConstraints.allows(pet, PetOwnership.of(pet), ErrandCategory.GIFT)) {
            GiftingSettings.current().ifPresent(settings -> pet.giftIntentions().note(occasion.kind(), occasion.keepsake(), now,
                rests.remaining(ErrandIds.GIFT_OWNER, now), pet.getRandom(), settings));
        }
    }

    /** @return whether the pet is on its way to the desk the results of that exam are up at */
    private boolean visitingResultsOf(ResourceLocation exam) {
        Optional<GlobalPos> desk = pet.licences().get(exam).paper().map(ExamStage.Sat::desk);
        return errands.running().map(Running::plan)
            .filter(plan -> plan instanceof CheckResultsErrand.Visit visit && Optional.of(visit.desk()).equals(desk))
            .isPresent();
    }

    private void decide(long now, String trigger) {
        LivePetView view = LivePetView.of(pet);
        Permits permits = permits(view);
        List<ErrandType<?, ?>> offered = JobWork.errandsOf(pet);
        forgetUnavailable(offered, permits);

        Optional<Running> was = executor.running();
        ErrandType<?, ?> previous = justBefore(was, log, now);
        String cause = trigger;
        int floor = Integer.MIN_VALUE;
        if (was.isPresent()) {
            Optional<Outcome> end = Continuation.endOf(was.get(), isOffered(offered, was.get().errand()), view, permits);
            if (end.isPresent()) {
                if (!executor.end(end.get(), now)) {
                    return;
                }
                cause = describe(end.get());
            } else {
                floor = was.get().priority();
            }
        }

        DecisionTrace trace = new DecisionTrace();
        Optional<Decision.Started> started = Decision.decide(offered, view, permits, rests, floor, pet.getRandom(), now, trace);
        // A pastime is a work, but not the pet's work: what it has no occasion for is no reason for the pet not to be at work.
        Set<ResourceLocation> work = offered.stream().filter(WorkErrand.class::isInstance)
            .filter(type -> type.category() != ErrandCategory.PASTIME).map(ErrandType::id).collect(Collectors.toSet());
        whyNot = WhyNot.of(trace, work::contains, now).map(found -> found.lastingFrom(whyNot));
        if (started.isPresent()) {
            if (executor.running().isPresent()) {
                if (!executor.end(Outcome.interrupted("higher"), now)) {
                    return;
                }
                cause = "higher";
            }
            start(started.get(), previous, now);
            log.switched(now, was.map(Running::errand).orElse(null), started.get().type().id(), cause, started.get().ranking());
        } else if (was.isPresent() && executor.running().isEmpty()) {
            log.switched(now, was.get().errand(), null, cause, List.of());
        }
    }

    /**
     * @return the errand the pet was on a moment ago: the one it is on, or the one that ended in the tick before, since an
     *         errand that ends by itself, such as a fight that is over for a foe, leaves the pet on none when it decides
     */
    @Nullable
    static ErrandType<?, ?> justBefore(Optional<Running> was, DecisionLog log, long now) {
        return was.<ErrandType<?, ?>>map(Running::type)
            .or(() -> log.lastEnded().filter(ended -> ended.gameTime() >= now - 1).map(DecisionLog.Ended::errand).map(Errands::get))
            .orElse(null);
    }

    /** @return whether the errand is among those offered, by its id, since a reload of the data makes new types */
    static boolean isOffered(List<ErrandType<?, ?>> offered, ResourceLocation errand) {
        return offered.stream().anyMatch(type -> type.id().equals(errand));
    }

    private void start(Decision.Started started, @Nullable ErrandType<?, ?> previous, long now) {
        // Said before the errand begins, so that what its first beat has the pet show is the face it is left with.
        if (started.type().category() == ErrandCategory.PASTIME) {
            pet.triggerReaction(PetReaction.PLAYFUL);
        }
        executor.start(started.type(), started.offer().plan(), started.settings(), started.routine(), now);
        // Setting off to fight, rather than turning from one way of fighting to another, is when a pet
        // shouts its battle cry.
        started.settings().startVoice().ifPresent(voice -> {
            if (previous == null || previous.category() != started.type().category()) {
                PetSpeech.say(pet, voice);
            }
        });
    }

    private Permits permits(LivePetView view) {
        float pastimes = PetConstraints.pastimesOf(pet);
        return category -> PetConstraints.allows(pet, view.ownership(), pastimes, category);
    }

    /** Erases the progress memories of errands the pet can currently not pursue. */
    private void forgetUnavailable(List<ErrandType<?, ?>> offered, Permits permits) {
        Forgetting.of(Errands.all(), WorkActions.all(), offered, permits).forEach(pet.getBrain()::eraseMemory);
    }

    private static String describe(Outcome outcome) {
        return switch (outcome) {
            case Outcome.Done done -> "done";
            case Outcome.GaveUp gaveUp -> gaveUp.reason();
            case Outcome.Interrupted interrupted -> interrupted.cause();
        };
    }
}
