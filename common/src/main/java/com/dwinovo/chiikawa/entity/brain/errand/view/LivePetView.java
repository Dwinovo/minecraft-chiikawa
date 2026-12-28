package com.dwinovo.chiikawa.entity.brain.errand.view;

import com.dwinovo.chiikawa.episode.Casting;
import com.dwinovo.chiikawa.episode.Episodes;
import com.dwinovo.chiikawa.block.ExamDeskBlockEntity;
import com.dwinovo.chiikawa.camera.PhotoOutlook;
import com.dwinovo.chiikawa.camera.PhotoScout;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.entity.brain.combat.Arms;
import com.dwinovo.chiikawa.entity.brain.combat.Ground;
import com.dwinovo.chiikawa.entity.brain.constraint.AnchorSettings;
import com.dwinovo.chiikawa.entity.brain.constraint.PetAnchor;
import com.dwinovo.chiikawa.entity.brain.constraint.PetConstraints;
import com.dwinovo.chiikawa.entity.brain.constraint.PetOwnership;
import com.dwinovo.chiikawa.entity.brain.errand.LackKey;
import com.dwinovo.chiikawa.entity.brain.errand.decide.WhyNot;
import com.dwinovo.chiikawa.entity.brain.personality.Personality;
import com.dwinovo.chiikawa.entity.brain.personality.PetPersonalities;
import com.dwinovo.chiikawa.entity.brain.sensor.PetAttackbleEntitySensor;
import com.dwinovo.chiikawa.entity.brain.sensor.PetSurroundingsSensor;
import com.dwinovo.chiikawa.entity.brain.sensor.SurroundingsSettings;
import com.dwinovo.chiikawa.gifting.GiftOutlook;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitMemory;
import com.dwinovo.chiikawa.init.InitTag;
import com.dwinovo.chiikawa.music.Playable;
import com.dwinovo.chiikawa.music.PlaybackMode;
import com.dwinovo.chiikawa.music.ServerMusicSystem;
import com.dwinovo.chiikawa.qualification.PetExams;
import com.dwinovo.chiikawa.shop.NearestShop;
import com.dwinovo.chiikawa.shop.ShopBasket;
import com.dwinovo.chiikawa.shop.Wallet;
import com.dwinovo.chiikawa.task.PetTask;
import com.dwinovo.chiikawa.utils.Utils;
import com.dwinovo.chiikawa.whistle.WhistleHeard;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;

/**
 * A view of a live pet, for one evaluation. Each fact is worked out the first time an errand asks
 * for it and kept, so that what a priority level does not look at costs nothing and every errand
 * that does look sees the same pet. Made afresh for the next evaluation; never kept.
 *
 * <p>Version-sensitive reads of the pet and its level live here and nowhere in the errands.
 */
public final class LivePetView implements PetView {
    private final AbstractPet pet;
    private final Lazy<GlobalPos> pos;
    private final Lazy<DayPhase> phase;
    private final Lazy<Boolean> bedsWork;
    private final Lazy<ResourceLocation> species;
    private final Lazy<Weather> weather;
    private final Lazy<Boolean> underSky;
    private final Lazy<Surroundings> surroundings;
    private final Lazy<Boolean> ownerWorking;
    private final Lazy<Boolean> ownerReturned;
    private final Lazy<Boolean> ownerFinishedWork;
    private final Lazy<Optional<String>> neighbourPerformance;
    private final Lazy<Optional<LackKey>> lack;
    private final Lazy<Optional<GlobalPos>> freeBed;
    private final Lazy<PetOwnership> ownership;
    private final Lazy<Personality> personality;
    private final Lazy<PetAnchor> anchor;
    private final Lazy<AnchorSettings.Follow> follow;
    private final Lazy<PerceivedTargets> targets;
    private final Lazy<Optional<PetTask>> slip;
    private final Lazy<Optional<GlobalPos>> ownerPos;
    private final Lazy<Boolean> eager;
    private final Lazy<Optional<GlobalPos>> offeringBoard;
    private final Lazy<Optional<GlobalPos>> shopWorthVisiting;
    private final Lazy<Optional<RoleOffer>> encounter;
    private final Lazy<Optional<RoleOffer>> roleCall;
    private final Lazy<Boolean> carryingGift;
    private final Lazy<GiftOutlook> gift;
    private final Lazy<Optional<GlobalPos>> ownerBedside;
    private final Lazy<Boolean> attackCoolingDown;
    private final Lazy<Boolean> hasArrows;
    private final Lazy<Boolean> hasSeeds;
    private final Lazy<Optional<Attacker>> attacker;
    private final Lazy<Set<Ground>> foeGrounds;
    private final Lazy<Arms> arms;
    private final Lazy<Optional<PetExams.Summons>> examToSit;
    private final Lazy<Optional<GlobalPos>> resultsDesk;
    private final Lazy<Boolean> seatedAtExam;
    private final Lazy<Optional<GlobalPos>> whistleHeard;
    private final Lazy<PhotoOutlook> photo;

    private LivePetView(AbstractPet pet) {
        this.pet = pet;
        Level level = pet.level();
        this.pos = new Lazy<>(() -> GlobalPos.of(level.dimension(), pet.blockPosition()));
        // A level without a day cycle, like the Nether, stays at its fixed time of day.
        this.phase = new Lazy<>(() -> DayPhase.in(level));
        this.bedsWork = new Lazy<>(() -> level.dimensionType().bedWorks());
        this.species = new Lazy<>(() -> BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()));
        this.weather = new Lazy<>(this::findWeather);
        this.underSky = new Lazy<>(() -> PetSurroundingsSensor.exposed(level, pet.blockPosition()));
        this.surroundings = new Lazy<>(() -> pet.getBrain().getMemory(InitMemory.SURROUNDINGS.get()).orElse(Surroundings.NONE));
        this.ownerWorking = new Lazy<>(this::findOwnerWorking);
        this.ownerReturned = new Lazy<>(this::findOwnerReturned);
        this.ownerFinishedWork = new Lazy<>(this::findOwnerFinishedWork);
        this.neighbourPerformance = new Lazy<>(this::findNeighbourPerformance);
        this.lack = new Lazy<>(() -> pet.getMind().whyNot().flatMap(WhyNot::lack));
        this.freeBed = new Lazy<>(this::findFreeBed);
        this.ownership = new Lazy<>(() -> PetOwnership.of(pet));
        this.personality = new Lazy<>(() -> PetPersonalities.of(pet.getType()));
        this.anchor = new Lazy<>(() -> PetConstraints.anchorOf(pet, ownership()));
        this.follow = new Lazy<>(() -> AnchorSettings.current().map(AnchorSettings::follow).orElse(AnchorSettings.Follow.NONE));
        this.targets = new Lazy<>(() -> PerceivedTargets.capture(pet));
        this.slip = new Lazy<>(pet::getTask);
        this.ownerPos = new Lazy<>(() -> pet.getOwner() instanceof Player owner
            ? Optional.of(GlobalPos.of(owner.level().dimension(), owner.blockPosition())) : Optional.empty());
        this.eager = new Lazy<>(pet::isEager);
        this.offeringBoard = new Lazy<>(this::findOfferingBoard);
        this.shopWorthVisiting = new Lazy<>(this::findShopWorthVisiting);
        this.encounter = new Lazy<>(this::findEncounter);
        this.roleCall = new Lazy<>(this::findRoleCall);
        this.carryingGift = new Lazy<>(() -> pet.getOwner() instanceof Player && !pet.getPendingGift().isEmpty());
        this.gift = new Lazy<>(() -> GiftOutlook.of(pet));
        this.ownerBedside = new Lazy<>(this::findOwnerBedside);
        this.attackCoolingDown = new Lazy<>(() -> pet.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_COOLING_DOWN));
        this.hasArrows = new Lazy<>(() -> !Utils.getArrow(pet).isEmpty());
        this.hasSeeds = new Lazy<>(() -> !Utils.getSeed(pet).isEmpty());
        this.attacker = new Lazy<>(() -> Attacker.of(pet));
        this.foeGrounds = new Lazy<>(() -> PetAttackbleEntitySensor.allowed(pet));
        this.arms = new Lazy<>(() -> Arms.of(pet));
        this.examToSit = new Lazy<>(() -> PetExams.toSit(pet)
            .filter(summons -> ExamDeskBlockEntity.at(level, summons.desk()).isPresent()));
        this.resultsDesk = new Lazy<>(() -> PetExams.resultsDesk(pet)
            .filter(desk -> ExamDeskBlockEntity.at(level, desk).isPresent()));
        this.seatedAtExam = new Lazy<>(() -> PetExams.seatedAtExam(pet));
        this.whistleHeard = new Lazy<>(() -> WhistleHeard.by(pet));
        this.photo = new Lazy<>(() -> PhotoScout.outlook(pet));
    }

    /** @return a view of this pet as it is now */
    public static LivePetView of(AbstractPet pet) {
        return new LivePetView(pet);
    }

    @Override
    public GlobalPos pos() {
        return pos.get();
    }

    @Override
    public DayPhase phase() {
        return phase.get();
    }

    @Override
    public boolean bedsWork() {
        return bedsWork.get();
    }

    @Override
    public ResourceLocation species() {
        return species.get();
    }

    @Override
    public Weather weather() {
        return weather.get();
    }

    @Override
    public boolean underSky() {
        return underSky.get();
    }

    @Override
    public Surroundings surroundings() {
        return surroundings.get();
    }

    @Override
    public boolean ownerWorking() {
        return ownerWorking.get();
    }

    @Override
    public boolean ownerReturned() {
        return ownerReturned.get();
    }

    @Override
    public boolean ownerFinishedWork() {
        return ownerFinishedWork.get();
    }

    @Override
    public Optional<String> neighbourPerformance() {
        return neighbourPerformance.get();
    }

    @Override
    public Optional<LackKey> lack() {
        return lack.get();
    }

    @Override
    public Optional<GlobalPos> freeBed() {
        return freeBed.get();
    }

    @Override
    public PetOwnership ownership() {
        return ownership.get();
    }

    @Override
    public Personality personality() {
        return personality.get();
    }

    @Override
    public PetAnchor anchor() {
        return anchor.get();
    }

    @Override
    public AnchorSettings.Follow follow() {
        return follow.get();
    }

    @Override
    public PerceivedTargets targets() {
        return targets.get();
    }

    @Override
    public Optional<PetTask> slip() {
        return slip.get();
    }

    @Override
    public Optional<GlobalPos> ownerPos() {
        return ownerPos.get();
    }

    @Override
    public boolean eager() {
        return eager.get();
    }

    @Override
    public Optional<GlobalPos> offeringBoard() {
        return offeringBoard.get();
    }

    @Override
    public Optional<GlobalPos> shopWorthVisiting() {
        return shopWorthVisiting.get();
    }

    @Override
    public Optional<RoleOffer> encounter() {
        return encounter.get();
    }

    @Override
    public Optional<RoleOffer> roleCall() {
        return roleCall.get();
    }

    @Override
    public boolean carryingGift() {
        return carryingGift.get();
    }

    @Override
    public GiftOutlook gift() {
        return gift.get();
    }

    @Override
    public Optional<GlobalPos> ownerBedside() {
        return ownerBedside.get();
    }

    @Override
    public boolean attackCoolingDown() {
        return attackCoolingDown.get();
    }

    @Override
    public boolean hasArrows() {
        return hasArrows.get();
    }

    @Override
    public boolean hasSeeds() {
        return hasSeeds.get();
    }

    @Override
    public Optional<Attacker> attacker() {
        return attacker.get();
    }

    @Override
    public Set<Ground> foeGrounds() {
        return foeGrounds.get();
    }

    @Override
    public Arms arms() {
        return arms.get();
    }

    /**
     * The song on the held music box, as the pet would play on from it: asked every time the pet decides what to do, so
     * it only reads. What it last started is the pet's own memory; a slip that counts the work is a street performance.
     */
    @Override
    public Optional<Playable> playable(boolean onSlip) {
        return Playable.of(Playable.held(pet.getMainHandItem()), PlaybackMode.get(pet.getMainHandItem()),
            pet.getBrain().getMemory(InitMemory.MUSICIAN_LAST_MUSIC_SIGNATURE.get()), onSlip,
            track -> ServerMusicSystem.library(pet.level().getServer()).getTrack(track).isPresent());
    }

    @Override
    public Optional<PetExams.Summons> examToSit() {
        return examToSit.get();
    }

    @Override
    public Optional<GlobalPos> resultsDesk() {
        return resultsDesk.get();
    }

    @Override
    public boolean seatedAtExam() {
        return seatedAtExam.get();
    }

    @Override
    public Optional<GlobalPos> whistleHeard() {
        return whistleHeard.get();
    }

    @Override
    public PhotoOutlook photo() {
        return photo.get();
    }

    @Override
    public boolean keepsakeOnMind() {
        return pet.getBrain().hasMemoryValue(InitMemory.KEEPSAKE_ON_MIND.get());
    }

    @Override
    public Optional<PickableItem> keepsakeLying() {
        return pet.getBrain().getMemory(InitMemory.KEEPSAKE_SEEN.get())
            .flatMap(found -> PickableItem.keepsake(pet, found));
    }

    @Override
    public Optional<PickableItem> pickable(UUID item) {
        return pet.level() instanceof ServerLevel level && level.getEntity(item) instanceof ItemEntity found
            ? PickableItem.of(pet, found) : Optional.empty();
    }

    @Override
    public Optional<UUID> nearestVisible(Onlooker kind, float range) {
        return pet.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
            .flatMap(seen -> seen.findClosest(entity -> kind.matches(entity) && pet.distanceToSqr(entity) <= range * range))
            .map(LivingEntity::getUUID);
    }

    @Override
    public Optional<GlobalPos> whereIs(UUID creature) {
        return pet.level() instanceof ServerLevel level && level.getEntity(creature) instanceof LivingEntity found && found.isAlive()
            ? Optional.of(GlobalPos.of(found.level().dimension(), found.blockPosition())) : Optional.empty();
    }

    /** As a cat finds its owner's bed to lie at the foot of: the bed the owner is asleep in, and the block past its foot. */
    private Optional<GlobalPos> findOwnerBedside() {
        Level level = pet.level();
        if (!(pet.getOwner() instanceof Player owner) || !owner.isSleeping()) {
            return Optional.empty();
        }
        return owner.getSleepingPos().filter(bed -> level.getBlockState(bed).is(BlockTags.BEDS)).map(bed -> GlobalPos.of(level.dimension(),
            level.getBlockState(bed).getOptionalValue(BedBlock.FACING).map(facing -> bed.relative(facing.getOpposite())).orElse(bed)));
    }

    /** What falls on the pet: the level's weather, where its biome lets rain fall as rain. */
    private Weather findWeather() {
        Level level = pet.level();
        return Weather.of(level.isRaining(), level.isThundering(),
            level.getBiome(pet.blockPosition()).value().getPrecipitationAt(pet.blockPosition()) == Biome.Precipitation.RAIN);
    }

    /** As the owner is seen to be at work: swinging at it, a tool or a block in the hand. */
    private boolean findOwnerWorking() {
        return pet.getOwner() instanceof Player owner && owner.level() == pet.level() && PetSurroundingsSensor.atWork(owner);
    }

    private boolean findOwnerFinishedWork() {
        long now = pet.level().getGameTime();
        return SurroundingsSettings.current().filter(settings -> pet.getBrain().getMemory(InitMemory.OWNER_SEEN.get())
            .filter(seen -> seen.finishedWork(now, settings.settleTicks(), settings.spellTicks(), settings.finishedTicks()))
            .isPresent()).isPresent();
    }

    /** The performance of the nearest pet the sensor saw, which the sensor lists nearest first. */
    private Optional<String> findNeighbourPerformance() {
        return surroundings().creatures().stream()
            .filter(seen -> seen.kind().is(InitTag.PETS))
            .map(seen -> pet.level() instanceof ServerLevel level ? level.getEntity(seen.id()) : null)
            .filter(found -> found instanceof AbstractPet neighbour && neighbour.isAlive())
            .map(found -> ((AbstractPet) found).getPerformance())
            .findFirst().filter(performance -> !performance.isEmpty());
    }

    private boolean findOwnerReturned() {
        long now = pet.level().getGameTime();
        return SurroundingsSettings.current().filter(settings -> pet.getBrain().getMemory(InitMemory.OWNER_SEEN.get())
            .filter(seen -> seen.returned(now, settings.returnedTicks())).isPresent()).isPresent();
    }

    /**
     * As a cat finds a bed to lie on, only the one the sensor remembers, and only while it is {@link PetBed#isFreeFor free
     * for} this pet.
     */
    private Optional<GlobalPos> findFreeBed() {
        Level level = pet.level();
        return pet.getBrain().getMemory(MemoryModuleType.NEAREST_BED)
            .filter(level::isLoaded)
            .filter(head -> PetBed.isFreeFor(pet, head))
            .map(head -> GlobalPos.of(level.dimension(), head));
    }

    private Optional<GlobalPos> findOfferingBoard() {
        Level level = pet.level();
        return pet.getBrain().getMemory(InitMemory.NEAREST_BOARD.get())
            .filter(level::isLoaded)
            .flatMap(pos -> level.getBlockEntity(pos, InitBlockEntities.LABOR_BOARD.get()))
            .filter(board -> board.offersSlipTo(pet))
            .map(board -> GlobalPos.of(level.dimension(), board.getBlockPos()));
    }

    /**
     * The shop the pet remembers, while there is a reason to go: something it likes, on
     * sale, and within what it is carrying. Asked every time the pet decides what to do,
     * so it only reads: the choosing of what to buy happens again at the counter.
     */
    private Optional<GlobalPos> findShopWorthVisiting() {
        return NearestShop.of(pet)
            .filter(shop -> ShopBasket.wantsAnything(personality(), shop.catalog(),
                Wallet.count(pet.getBackpack()), ShopBasket.carriedIn(pet.getBackpack())))
            .map(shop -> GlobalPos.of(pet.level().dimension(), shop.getBlockPos()));
    }

    /**
     * The episode the sensor thought of, while the pet is in none and the others would still play it: the sensor thought of
     * it a moment ago, and any of them may have changed since.
     */
    private Optional<RoleOffer> findEncounter() {
        long now = pet.level().getGameTime();
        return pet.getBrain().getMemory(InitMemory.ENCOUNTER.get())
            .filter(found -> pet.getMind().errands().seat().isEmpty() && Casting.stillOn(pet, found, now))
            .map(found -> new RoleOffer(found.id(), found.definition(), found.definition().trigger().lead(), Optional.empty(),
                found.cast().entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, member -> member.getValue().getUUID()))));
    }

    /** The role the pet has its place in, while the episode is under way. */
    private Optional<RoleOffer> findRoleCall() {
        return pet.getMind().errands().seat().flatMap(seat -> Episodes.of((ServerLevel) pet.level()).running(seat.episode())
            .map(episode -> new RoleOffer(episode.definitionId(), episode.definition(), seat.role(), Optional.of(episode.id()),
                episode.cast())));
    }
}
