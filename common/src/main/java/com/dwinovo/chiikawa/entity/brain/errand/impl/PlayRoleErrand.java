package com.dwinovo.chiikawa.entity.brain.errand.impl;

import com.dwinovo.chiikawa.entity.brain.errand.Check;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandCategory;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandSettings;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandTunings;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandType;
import com.dwinovo.chiikawa.entity.brain.errand.Offer;
import com.dwinovo.chiikawa.entity.brain.errand.Offers;
import com.dwinovo.chiikawa.entity.brain.errand.Plan;
import com.dwinovo.chiikawa.entity.brain.errand.rest.RestStore;
import com.dwinovo.chiikawa.entity.brain.errand.run.Routine;
import com.dwinovo.chiikawa.entity.brain.errand.step.AwaitCast;
import com.dwinovo.chiikawa.entity.brain.errand.step.OpenEpisode;
import com.dwinovo.chiikawa.entity.brain.errand.step.RoleRun;
import com.dwinovo.chiikawa.entity.brain.errand.view.PetView;
import com.dwinovo.chiikawa.entity.brain.errand.view.RoleOffer;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

/**
 * Plays a role in an episode. There is one for each side of how a pet comes to a role: {@code socialize} takes up the
 * lead role, of an episode the pet has thought of on looking around (see {@code PetSocialSensor}) or is taking again after
 * it was loaded, and {@code cooperate} takes the role the pet has said yes to when asked. What the role then does is the
 * episode's; this only takes it through the stages.
 *
 * <p>How much it matters is the role's, not the errand's: it says so in the episode. The lead's role is ranked above
 * pottering about and below any of the pet's errands and work, so a scene fills idle time and never gets in the way of a
 * job, and it starts only on a companion within the anchor's reach and keeps going while the companion stays within the
 * leash. A role said yes to is above work's, so something that needs doing does not take the pet away once it has.
 *
 * <p>If the pet leaves off the role while the episode is under way, however it does, the episode is off.
 */
public final class PlayRoleErrand implements ErrandType<PlayRoleErrand.Playing, ErrandTunings.Role> {
    /**
     * Playing a role.
     *
     * @param offer the role
     */
    public record Playing(RoleOffer offer) implements Plan {
        @Override
        public Optional<GlobalPos> destination(PetView view) {
            return offer.definition().walks(offer.role()) ? view.whereIs(offer.companion()) : Optional.empty();
        }
    }

    private final ResourceLocation id;
    private final boolean leads;

    /**
     * @param id the errand's id
     * @param leads whether it is for the lead role, or for a role the pet was asked to take
     */
    public PlayRoleErrand(ResourceLocation id, boolean leads) {
        this.id = id;
        this.leads = leads;
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public ErrandCategory category() {
        return ErrandCategory.SOCIAL;
    }

    @Override
    public Codec<ErrandTunings.Role> tuningCodec() {
        return ErrandTunings.Role.CODEC;
    }

    @Override
    public Offers<Playing> offers(PetView view, ErrandTunings.Role tuning) {
        return offered(view).map(offer -> Offers.of(Offer.of(new Playing(offer))))
            .orElseGet(() -> Offers.none(Check.fail(leads ? "no_partner" : "not_asked")));
    }

    @Override
    public int priority(PetView view, ErrandSettings<ErrandTunings.Role> settings) {
        return offered(view).map(offer -> offer.played().priority()).orElse(settings.priority());
    }

    /** A role that was asked for is kept while the pet has its place in the episode. */
    @Override
    public Check stillWanted(Playing plan, PetView view, ErrandTunings.Role tuning) {
        return leads || view.roleCall().filter(call -> call.episode().equals(plan.offer().episode())).isPresent()
            ? Check.OK : Check.fail("not_asked");
    }

    @Override
    public Routine routine(Playing plan, ErrandSettings<ErrandTunings.Role> settings) {
        ErrandTunings.Role tuning = settings.tuning();
        RoleRun run = new RoleRun(plan.offer(), tuning.speed(), tuning.arriveMargin());
        Routine routine = plan.offer().episode().isPresent()
            ? Routine.of(run.stages())
            : Routine.of(
                Routine.step(() -> new OpenEpisode(run)),
                Routine.step(() -> new AwaitCast(run, tuning.replyTicks())),
                run.stages());
        return routine.releasing(run::end);
    }

    /** The role's errand takes its priority from the episode, so its file has none of its own to set. */
    @Override
    public Optional<String> problem(ErrandSettings<ErrandTunings.Role> settings) {
        return settings.priority() == 0 ? Optional.empty()
            : Optional.of("the priority is the role's, set in its episode, so it must be 0 here");
    }

    @Override
    public RestStore.Kind restStore() {
        return RestStore.shared();
    }

    private Optional<RoleOffer> offered(PetView view) {
        Optional<RoleOffer> taken = view.roleCall().filter(call -> call.leads() == leads);
        return leads ? taken.or(view::encounter) : taken;
    }
}
