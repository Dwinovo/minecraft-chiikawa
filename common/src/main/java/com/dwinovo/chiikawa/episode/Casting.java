package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.constraint.PetConstraints;
import com.dwinovo.chiikawa.entity.brain.constraint.PetOwnership;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandCategory;
import com.dwinovo.chiikawa.entity.brain.errand.ErrandIds;
import com.dwinovo.chiikawa.init.InitMemory;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;

/**
 * Who may play which role with whom. Asked by the sensor when a pet looks around, and again by the pet's view as it
 * decides, since the others may have got busy in between.
 */
public final class Casting {
    private Casting() {
    }

    /**
     * An episode the pet could set off now with pets it can see, each weighed by its chance. Episodes are thought of in id
     * order; for each other role the pet goes for the most preferred kind it can find, the nearest one of those.
     *
     * @param gameTime the current game time
     * @return the episode, not yet under way
     */
    public static Optional<Encounter> encounter(AbstractPet pet, long gameTime) {
        List<AbstractPet> seen = seenBy(pet);
        for (Map.Entry<ResourceLocation, EpisodeDefinition> entry : EpisodeDefinitions.all().entrySet()) {
            EpisodeDefinition definition = entry.getValue();
            if (!(definition.trigger() instanceof EpisodeTrigger.Encounter trigger) || !takes(definition, trigger.lead(), pet)
                    || pet.getRandom().nextFloat() >= trigger.chance()) {
                continue;
            }
            Optional<Map<String, AbstractPet>> cast = fill(entry.getKey(), definition, pet, seen, gameTime);
            if (cast.isPresent()) {
                return Optional.of(new Encounter(entry.getKey(), definition, cast.get()));
            }
        }
        return Optional.empty();
    }

    /**
     * The cast of an episode that something which happened to a pet sets off: that pet has the lead, which it is not
     * asked for and need not be idle to get, since it takes it up when it can; the others are cast as they are for any
     * episode, from those it can see.
     *
     * @param lead the pet it happened to
     * @return a pet for every role, or nothing if the lead cannot play its own or one of the others has nobody
     */
    public static Optional<Map<String, AbstractPet>> around(ResourceLocation id, EpisodeDefinition definition,
            AbstractPet lead, long gameTime) {
        return open(lead) && takes(definition, definition.trigger().lead(), lead)
            ? fill(id, definition, lead, seenBy(lead), gameTime) : Optional.empty();
    }

    /** @return whether the pets an episode was thought of with would still play it */
    public static boolean stillOn(AbstractPet lead, Encounter encounter, long gameTime) {
        String leading = encounter.definition().trigger().lead();
        return takes(encounter.definition(), leading, lead) && encounter.cast().entrySet().stream()
            .filter(member -> !member.getKey().equals(leading))
            .allMatch(member -> rank(encounter.id(), encounter.definition(), member.getKey(), lead, member.getValue(), gameTime)
                .isPresent());
    }

    /**
     * Whether {@code candidate} would play this role with {@code lead} now: near enough, of a kind that plays it, not
     * played with the lead too lately, and being and having what the role asks. A pet in a bound role must also be free —
     * permitted to play along by its own owner, in no other episode, and doing nothing but pottering about. What it will
     * say to being asked is its own to decide when it is, see {@link #saysYes}; this is what can be known beforehand.
     *
     * @return the candidate's place among those who may play the role, empty if it would not
     */
    public static OptionalInt rank(ResourceLocation id, EpisodeDefinition definition, String role, AbstractPet lead,
            AbstractPet candidate, long gameTime) {
        double reach = definition.trigger().noticeDistance();
        if (candidate == lead || !candidate.isAlive() || !(lead.level() instanceof ServerLevel level)
                || candidate.level() != level || lead.distanceToSqr(candidate) > reach * reach) {
            return OptionalInt.empty();
        }
        EpisodeRole wanted = definition.role(role);
        OptionalInt rank = wanted.rank(typeOf(candidate));
        if (rank.isEmpty()
                || Episodes.of(level).cooling(id, lead.getUUID(), candidate.getUUID(), gameTime)
                || !takes(definition, role, candidate)
                || !wanted.conditions().stream().allMatch(condition -> condition.holds(candidate, gameTime))
                || wanted.bound() && !free(candidate)) {
            return OptionalInt.empty();
        }
        return rank;
    }

    /**
     * Whether a pet that is asked to take a role says yes: its owner lets it play, it is not resting from this episode with
     * the pet that asks, it is in no other, and what it is asked with matters more than what it is doing, or it is doing
     * nothing. So a pet at work is never pulled off it and one pottering about is.
     *
     * @param askPriority how much the role of the pet that asks matters
     * @param running the priority of the errand the pet is on, or none
     */
    public static boolean saysYes(boolean permitted, boolean resting, boolean taken, int askPriority, OptionalInt running) {
        return permitted && !resting && !taken && (running.isEmpty() || askPriority > running.getAsInt());
    }

    /**
     * Whether a pet of this kind, with what it has on it, can play the role: every part of it is asked in turn, and what
     * an earlier one gets the pet counts for the later ones.
     */
    private static boolean takes(EpisodeDefinition definition, String role, AbstractPet pet) {
        if (definition.role(role).rank(typeOf(pet)).isEmpty()) {
            return false;
        }
        List<ItemStack> provided = new ArrayList<>();
        for (EpisodePart part : definition.partsOf(role)) {
            if (!part.able(pet, provided)) {
                return false;
            }
            part.provides().ifPresent(provided::add);
        }
        return true;
    }

    /** @return a pet for every role, the lead included, or nothing if one of them has nobody */
    private static Optional<Map<String, AbstractPet>> fill(ResourceLocation id, EpisodeDefinition definition, AbstractPet lead,
            List<AbstractPet> seen, long gameTime) {
        Map<String, AbstractPet> cast = new LinkedHashMap<>();
        cast.put(definition.trigger().lead(), lead);
        for (String role : definition.roles().keySet()) {
            if (cast.containsKey(role)) {
                continue;
            }
            AbstractPet best = null;
            int bestRank = Integer.MAX_VALUE;
            // Nearest first, so the first of each kind found is the nearest of that kind.
            for (AbstractPet candidate : seen) {
                OptionalInt rank = cast.containsValue(candidate) ? OptionalInt.empty()
                    : rank(id, definition, role, lead, candidate, gameTime);
                if (rank.isPresent() && rank.getAsInt() < bestRank) {
                    best = candidate;
                    bestRank = rank.getAsInt();
                }
            }
            if (best == null) {
                return Optional.empty();
            }
            cast.put(role, best);
        }
        return Optional.of(cast);
    }

    private static List<AbstractPet> seenBy(AbstractPet pet) {
        return pet.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
            .map(visible -> {
                List<AbstractPet> pets = new ArrayList<>();
                for (LivingEntity entity : visible.findAll(other -> other instanceof AbstractPet)) {
                    pets.add((AbstractPet) entity);
                }
                return pets;
            }).orElse(List.of());
    }

    /** Its owner lets it play, and it has a place in no episode. */
    private static boolean open(AbstractPet pet) {
        return PetConstraints.allows(pet, PetOwnership.of(pet), ErrandCategory.SOCIAL)
            && pet.getMind().errands().seat().isEmpty();
    }

    /**
     * Free to be asked: open to it, and only pottering about. A pet at work is never pulled off it to be asked into an
     * episode.
     */
    private static boolean free(AbstractPet pet) {
        return open(pet) && pet.getMind().errands().isOn(ErrandIds.WANDER);
    }

    private static Holder<EntityType<?>> typeOf(AbstractPet pet) {
        return pet.getType().builtInRegistryHolder();
    }
}
