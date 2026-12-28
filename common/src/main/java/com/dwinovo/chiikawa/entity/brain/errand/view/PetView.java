package com.dwinovo.chiikawa.entity.brain.errand.view;

import com.dwinovo.chiikawa.camera.PhotoOutlook;
import com.dwinovo.chiikawa.entity.brain.combat.Arms;
import com.dwinovo.chiikawa.entity.brain.combat.Ground;
import com.dwinovo.chiikawa.entity.brain.constraint.AnchorSettings;
import com.dwinovo.chiikawa.entity.brain.constraint.PetAnchor;
import com.dwinovo.chiikawa.entity.brain.constraint.PetOwnership;
import com.dwinovo.chiikawa.entity.brain.errand.LackKey;
import com.dwinovo.chiikawa.entity.brain.personality.Personality;
import com.dwinovo.chiikawa.gifting.GiftOutlook;
import com.dwinovo.chiikawa.music.Playable;
import com.dwinovo.chiikawa.qualification.PetExams;
import com.dwinovo.chiikawa.task.PetTask;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

/**
 * What an errand may know of a pet when it is only being considered: read-only questions with
 * plain answers. It holds no entity, no brain and no random, and has no setter, so an errand
 * cannot change the world while it is weighed, nor answer two ways to the same question; the
 * live pet's answers are worked out only when asked and kept for one evaluation, see
 * {@link LivePetView}. Tests build one by hand.
 *
 * <p>It holds the anchor derived from the directive but never the directive itself, so that no
 * errand bypasses the permission table.
 */
public interface PetView {
    /** @return the pet's block position */
    GlobalPos pos();

    /** @return the part of the day in the pet's level */
    DayPhase phase();

    /** @return whether the pet's level has a night worth sleeping through, which is where a bed works: not the Nether, where it is always dark */
    boolean bedsWork();

    /** @return which character the pet is, by the id of its entity type */
    ResourceLocation species();

    /** @return what falls on the pet: the weather of its level, as its biome lets it fall */
    Weather weather();

    /** @return whether the rain, if there is any, falls on the pet: nothing above it that stops motion */
    boolean underSky();

    /** @return what the pet sees within a few blocks of itself, as its sensor last looked */
    Surroundings surroundings();

    /** @return whether its owner, who is near, is at work with a tool in hand or a block to place: swinging at it */
    boolean ownerWorking();

    /** @return whether its owner, who is near, has lately come back after a while out of its sight */
    boolean ownerReturned();

    /** @return whether its owner, who is near, has lately left off a long spell of work */
    boolean ownerFinishedWork();

    /**
     * @return what the nearest other pet in sight is showing: its performance, the scene animations it is in, if it is in
     *         any; nothing when there is no pet or it is just standing about
     */
    Optional<String> neighbourPerformance();

    /** @return what the pet is short of, if its work has had nothing to offer for want of something */
    Optional<LackKey> lack();

    /**
     * @return the bed nearest the pet, while no one is in it and no pet is on it, as the pet lies on a bed that it may and
     *         the owner's stays the owner's
     */
    Optional<GlobalPos> freeBed();

    /** @return who the pet belongs to */
    PetOwnership ownership();

    /** @return how the pet's kind leans */
    Personality personality();

    /** @return where the pet may act */
    PetAnchor anchor();

    /** @return how far a pet at heel walks back from, as the anchor settings have it */
    AnchorSettings.Follow follow();

    /** @return what the sensors remember */
    PerceivedTargets targets();

    /** @return the slip the pet carries */
    Optional<PetTask> slip();

    /** @return where its owner is, while the owner is a player in the pet's level */
    Optional<GlobalPos> ownerPos();

    /** @return whether the pet is still in the mood after a proper meal */
    boolean eager();

    /** @return the nearest labor board, while it has a slip the pet would take */
    Optional<GlobalPos> offeringBoard();

    /** @return the nearest shop, while it sells something the pet likes and can afford */
    Optional<GlobalPos> shopWorthVisiting();

    /** @return the lead role of the episode this pet has thought of setting off, while the others would still play it */
    Optional<RoleOffer> encounter();

    /** @return the role this pet has its place in, while the episode is under way */
    Optional<RoleOffer> roleCall();

    /** @return whether the pet has something for its owner that it has not handed over */
    boolean carryingGift();

    /** @return whether the pet could set off with a present for its owner, and with what */
    GiftOutlook gift();

    /**
     * @return where a pet waits by its owner's bed while they sleep in it, which is beside the bed on the side of its foot,
     *         while the owner is asleep in a bed in the pet's level
     */
    Optional<GlobalPos> ownerBedside();

    /** @return whether the pet's attack cooldown is running */
    boolean attackCoolingDown();

    /** @return whether the pet carries arrows */
    boolean hasArrows();

    /** @return whether the pet carries a seed it could plant, on some soil or other */
    boolean hasSeeds();

    /** @return who hurt the pet lately, while the game's hurt-by memory holds it, if it was a creature that is its to answer */
    Optional<Attacker> attacker();

    /** @return the grounds the owner's orders let the pet fight on now; none for a pet told to sit */
    Set<Ground> foeGrounds();

    /** @return what the pet has to fight with */
    Arms arms();

    /**
     * @return whether the pet answers an attack: its orders let it fight for itself and it has a weapon in hand, or in its
     *         bag to take up. One that does not runs, see {@code flee}
     */
    default boolean fightsBack() {
        return foeGrounds().contains(Ground.SELF) && (arms().wielding() || arms().swap().isPresent());
    }

    /**
     * @param onSlip whether the pet carries a slip that counts the work of playing, which has it play the song over
     * @return the song the held music box selects, if the pet would play it now
     */
    Optional<Playable> playable(boolean onSlip);

    /** @return the exam the pet is signed up for and the desk it is to sit it at, while it can still sit it there */
    Optional<PetExams.Summons> examToSit();

    /** @return the exam desk the pet sat an exam at, while it has the results to go and see there this morning */
    Optional<GlobalPos> resultsDesk();

    /** @return whether the pet is in its chair at an exam desk, at the paper or handing it in, by what its errand says */
    boolean seatedAtExam();

    /** @return where a whistle was blown that this wild pet has set off for, once it has had time to react */
    Optional<GlobalPos> whistleHeard();

    /** @return whether the pet could take a photo now, and of what */
    PhotoOutlook photo();

    /**
     * @param item the id of an item the pet means to pick up
     * @return that item, while it is still there and still one the pets pick up; asked afresh of the world each time, not
     *         taken from what the sensor remembers, which may be a few ticks behind
     */
    Optional<PickableItem> pickable(UUID item);

    /** @return whether the pet is looking for a keepsake it misses, see {@code PetKeepsakeSensor} */
    boolean keepsakeOnMind();

    /** @return the keepsake it misses that it has seen lying, while it is still there to be taken back */
    Optional<PickableItem> keepsakeLying();

    /**
     * @param kind whom
     * @param range how near, in blocks
     * @return the id of the nearest of them the pet can see within that range
     */
    Optional<UUID> nearestVisible(Onlooker kind, float range);

    /**
     * @param creature the id of a creature, such as the one a pet means to photograph
     * @return where it is now, while it is alive in the pet's level; asked afresh of the world each time, since it moves
     */
    Optional<GlobalPos> whereIs(UUID creature);
}
