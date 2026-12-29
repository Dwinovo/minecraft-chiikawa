package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.PetMind;
import com.dwinovo.chiikawa.entity.brain.errand.inbox.Message;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One episode under way, or over and still putting back what it changed. It is told what its pets do and works out what
 * happens next; it never moves a pet, it tells it through its inbox and the pet plays its part as it sees fit.
 *
 * <p>It begins by waiting for those it asked to say yes, then goes through the stages. It is over once, when the last
 * stage is, or when it is called off: a pet in it leaving, being turned down, or taking too long. Either way the same
 * happens: the pets rest from it, are told it is over, and what is in the ledger is put back.
 */
public final class Episode {
    /** The stage of an episode that is still waiting for those it asked. */
    public static final int CASTING = -1;

    private final Episodes owner;
    private final UUID id;
    private final Identifier definitionId;
    /** The episode as it was when this began; none for one that was loaded without it, which is over. */
    @Nullable
    private EpisodeDefinition definition;
    private final Map<String, UUID> cast;
    /** The roles asked and not yet answered. */
    private final Set<String> asked;
    /** The roles that have done what the stage asks of them. */
    private final Set<String> done = new HashSet<>();
    /** The roles of a loaded episode whose pets have not taken their places again yet; the stages wait for them. */
    private final Set<String> awaiting = new HashSet<>();
    private final List<LedgerEntry> ledger = new ArrayList<>();
    private int stage = CASTING;
    private int stageTicks;
    private int ticks;
    private boolean performed;
    private boolean over;

    Episode(Episodes owner, UUID id, Identifier definitionId, @Nullable EpisodeDefinition definition,
            Map<String, UUID> cast, Set<String> asked) {
        this.owner = owner;
        this.id = id;
        this.definitionId = definitionId;
        this.definition = definition;
        this.cast = new LinkedHashMap<>(cast);
        this.asked = new HashSet<>(asked);
    }

    public UUID id() {
        return id;
    }

    public Identifier definitionId() {
        return definitionId;
    }

    /** @return the episode's definition, as it was when this began; an episode under way has one */
    public EpisodeDefinition definition() {
        return definition;
    }

    /** @return the index of the stage it is at, or {@link #CASTING} */
    public int stage() {
        return stage;
    }

    /** @return the pets in it, by role */
    public Map<String, UUID> cast() {
        return Map.copyOf(cast);
    }

    /** @return the pet in that role */
    public UUID member(String role) {
        return cast.get(role);
    }

    /** @return whether the pet plays that role in it */
    public boolean casts(String role, UUID pet) {
        return pet.equals(cast.get(role));
    }

    boolean involves(UUID pet) {
        return cast.containsValue(pet);
    }

    boolean running() {
        return !over;
    }

    /** @return whether there is nothing left of it */
    boolean finished() {
        return over && ledger.isEmpty();
    }

    /** A role's pet says what it will do about being asked. */
    public void answer(ServerLevel level, String role, boolean accepted) {
        if (over || !asked.contains(role)) {
            return;
        }
        if (!accepted) {
            end(level, false);
            return;
        }
        asked.remove(role);
        if (asked.isEmpty()) {
            enter(0);
        }
        owner.setDirty();
    }

    /** Begins it, if it is waiting for nobody. */
    void start() {
        if (asked.isEmpty()) {
            enter(0);
        }
    }

    /** A role has done what the stage it is at asks of it. */
    public void done(String role) {
        done.add(role);
    }

    /** A loaded pet has taken its place again. */
    public void rejoined(String role) {
        awaiting.remove(role);
    }

    /** A pet in it has stopped playing its part, so the episode is off; nothing to a pet that is only there to be seen. */
    public void leave(ServerLevel level, UUID pet) {
        boolean bound = definition != null && cast.entrySet().stream()
            .anyMatch(member -> member.getValue().equals(pet) && definition.role(member.getKey()).bound());
        if (!over && bound) {
            end(level, false);
        }
    }

    /** Writes a change that is to be put back when it is over. */
    public void record(LedgerEntry entry) {
        ledger.add(entry);
        owner.setDirty();
    }

    /** @return what the pet was handed, no longer to be put back */
    public Optional<ItemStack> takeHanded(UUID pet) {
        for (int i = 0; i < ledger.size(); i++) {
            if (ledger.get(i) instanceof LedgerEntry.Handed handed && handed.holder().equals(pet)) {
                ledger.remove(i);
                owner.setDirty();
                return Optional.of(handed.stack());
            }
        }
        return Optional.empty();
    }

    /** Takes out what is owed to a pet, for it to be put back now. */
    List<LedgerEntry> takeOwed(UUID pet) {
        List<LedgerEntry> owed = ledger.stream().filter(entry -> entry.owner().equals(pet)).toList();
        ledger.removeAll(owed);
        return owed;
    }

    /** One tick of it under way. */
    void tick(ServerLevel level) {
        ticks++;
        if (!EpisodeDefinitions.all().containsKey(definitionId) || !allThere(level) || ticks >= definition.maxTicks()) {
            end(level, false);
            return;
        }
        if (stage == CASTING || !awaiting.isEmpty()) {
            return;
        }
        stageTicks++;
        switch (definition.stages().get(stage).until().check(stageTicks, done, definition.boundRoles())) {
            case GOING_ON -> {
            }
            case OVER -> {
                if (stage + 1 < definition.stages().size()) {
                    enter(stage + 1);
                } else {
                    end(level, true);
                }
            }
            case FAILED -> end(level, false);
        }
    }

    /**
     * Whether every pet in it is still alive here, and a pet that is only there to be seen still as the role has it. A pet
     * of a loaded episode that has not taken its place again is waited for, for as long as the episode lasts.
     */
    private boolean allThere(ServerLevel level) {
        for (Map.Entry<String, UUID> member : cast.entrySet()) {
            if (awaiting.contains(member.getKey())) {
                continue;
            }
            if (!(level.getEntity(member.getValue()) instanceof AbstractPet pet) || !pet.isAlive()) {
                return false;
            }
            EpisodeRole role = definition.role(member.getKey());
            if (!role.bound() && !role.conditions().stream().allMatch(c -> c.holds(pet, level.getGameTime()))) {
                return false;
            }
        }
        return true;
    }

    private void enter(int next) {
        stage = next;
        stageTicks = 0;
        done.clear();
        performed |= definition.stages().get(next).performed();
        owner.setDirty();
    }

    /** It is over, played to the end or called off. */
    void end(ServerLevel level, boolean completed) {
        if (over) {
            return;
        }
        over = true;
        if (definition != null) {
            rest(level.getGameTime());
            for (String role : definition.boundRoles()) {
                if (level.getEntity(cast.get(role)) instanceof AbstractPet pet) {
                    PetMind.post(pet, new Message.EpisodeOver(id, completed));
                }
            }
        }
        putBack(level);
        owner.setDirty();
    }

    /** Each pet that took its role leaves this episode with the others alone for a while. */
    private void rest(long now) {
        long until = now + (performed ? definition.cooldownTicks() : definition.retryTicks());
        for (String role : definition.boundRoles()) {
            if (asked.contains(role)) {
                continue;
            }
            cast.forEach((other, pet) -> {
                if (!other.equals(role)) {
                    owner.rest(definitionId, cast.get(role), pet, until, now);
                }
            });
        }
    }

    /** Tells each pet something is owed to, while it is here, to put it back. */
    void putBack(ServerLevel level) {
        for (LedgerEntry entry : List.copyOf(ledger)) {
            Entity found = level.getEntity(entry.owner());
            if (found instanceof AbstractPet pet && pet.isAlive()) {
                ledger.remove(entry);
                PetMind.post(pet, new Message.Undo(entry, false));
                owner.setDirty();
            }
        }
    }

    Saved save() {
        return new Saved(id, definitionId, cast, asked.stream().sorted().toList(), done.stream().sorted().toList(),
            stage, stageTicks, ticks, performed, over, ledger);
    }

    /**
     * @return the episode a save holds. One that can no longer go on — its definition is gone or has changed its roles or
     *         stages, or it was still asking, which nobody remembers — is over, with its ledger still to be put back
     */
    static Episode load(Episodes owner, Saved saved) {
        EpisodeDefinition definition = EpisodeDefinitions.all().get(saved.definition());
        if (definition != null && !definition.roles().keySet().equals(saved.cast().keySet())) {
            definition = null;
        }
        Episode episode = new Episode(owner, saved.id(), saved.definition(), definition, saved.cast(),
            new HashSet<>(saved.asked()));
        episode.done.addAll(saved.done());
        episode.stage = saved.stage();
        episode.stageTicks = saved.stageTicks();
        episode.ticks = saved.ticks();
        episode.performed = saved.performed();
        episode.over = saved.over() || definition == null || episode.stage == CASTING
            || episode.stage >= definition.stages().size();
        episode.ledger.addAll(saved.ledger());
        if (!episode.over) {
            episode.awaiting.addAll(definition.boundRoles());
        }
        return episode;
    }

    /** An episode as the world's save holds it. */
    record Saved(UUID id, Identifier definition, Map<String, UUID> cast, List<String> asked, List<String> done,
            int stage, int stageTicks, int ticks, boolean performed, boolean over, List<LedgerEntry> ledger) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("Id").forGetter(Saved::id),
            Identifier.CODEC.fieldOf("Definition").forGetter(Saved::definition),
            Codec.unboundedMap(Codec.STRING, UUIDUtil.CODEC).fieldOf("Cast").forGetter(Saved::cast),
            Codec.STRING.listOf().fieldOf("Asked").forGetter(Saved::asked),
            Codec.STRING.listOf().fieldOf("Done").forGetter(Saved::done),
            Codec.INT.fieldOf("Stage").forGetter(Saved::stage),
            Codec.INT.fieldOf("StageTicks").forGetter(Saved::stageTicks),
            Codec.INT.fieldOf("Ticks").forGetter(Saved::ticks),
            Codec.BOOL.fieldOf("Performed").forGetter(Saved::performed),
            Codec.BOOL.fieldOf("Over").forGetter(Saved::over),
            // An entry that no longer reads is left out, and the rest are still owed.
            LedgerEntry.CODEC.listOf().promotePartial(error -> Constants.LOG.warn("[chiikawa-episode] {}", error))
                .fieldOf("Ledger").forGetter(Saved::ledger)
        ).apply(instance, Saved::new));
    }
}
