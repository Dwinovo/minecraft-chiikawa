package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.anim.runtime.Animator;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.init.InitEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jetbrains.annotations.Nullable;

/**
 * A friend that came out of a pet for a while (design 0.1.6, section 5): a small creature that trails after its pet and
 * does nothing else. It goes back when its pet shows the feeling it came out of, when its time is up, or when its pet is
 * no longer about, and leaves what its loot table says, as it does when it is killed. Which friend it is, and how it
 * goes, is its {@link PetSplit}'s say.
 */
public final class FleetingFriend extends PathfinderMob {
    /** The entity event the game has a creature that dies go up in smoke with. */
    private static final byte POOF = 60;
    private static final long DAY_TICKS = 24000L;
    private static final EntityDataAccessor<String> MODEL =
        SynchedEntityData.defineId(FleetingFriend.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ANIMATIONS =
        SynchedEntityData.defineId(FleetingFriend.class, EntityDataSerializers.STRING);

    private final Animator<Gait> animator = new Animator<>();
    @Nullable
    private ResourceLocation split;
    @Nullable
    private UUID pet;
    private int lifeTicks;
    /** The day time of the sunrise after it came out, which it does not outstay, slept up to or waited for. */
    private long sunrise;
    /** How long yet before a feeling can take it back. */
    private int settleTicks;
    /** Whether its pet has been about since the friend was loaded. */
    private boolean petSeen;

    public FleetingFriend(EntityType<? extends FleetingFriend> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 4.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    /** @return the friends of this pet that are about in the level */
    public static List<? extends FleetingFriend> of(ServerLevel level, UUID pet) {
        return level.getEntities(InitEntity.FLEETING_FRIEND.get(), friend -> friend.isAlive() && pet.equals(friend.pet));
    }

    /** Makes this the friend of that pet: which one of which split. */
    void comeOutOf(AbstractPet from, ResourceLocation splitId, PetSplit of, PetSplit.Friend friend) {
        split = splitId;
        pet = from.getUUID();
        lifeTicks = friend.maxLifeTicks();
        sunrise = (Math.floorDiv(level().getDayTime(), DAY_TICKS) + 1) * DAY_TICKS;
        settleTicks = of.settleTicks();
        petSeen = true;
        show(friend.model(), Optional.of(friend));
    }

    private void show(ResourceLocation model, Optional<PetSplit.Friend> friend) {
        entityData.set(MODEL, model.toString());
        entityData.set(ANIMATIONS, friend.map(found -> found.animations().toString()).orElse(""));
    }

    /** @return the name its model and texture go by, once it is known */
    public Optional<ResourceLocation> model() {
        return Optional.ofNullable(ResourceLocation.tryParse(entityData.get(MODEL))).filter(id -> !id.getPath().isEmpty());
    }

    /** @return the character whose animations it moves by, once it is known */
    public Optional<ResourceLocation> animations() {
        return Optional.ofNullable(ResourceLocation.tryParse(entityData.get(ANIMATIONS)))
            .filter(id -> !id.getPath().isEmpty());
    }

    public Animator<Gait> animator() {
        return animator;
    }

    /** @return the pet it came out of, while that one is here and alive */
    Optional<AbstractPet> pet() {
        return level() instanceof ServerLevel server && pet != null
            && server.getEntity(pet) instanceof AbstractPet found && found.isAlive() ? Optional.of(found) : Optional.empty();
    }

    Optional<PetSplit> split() {
        return Optional.ofNullable(split).flatMap(PetSplit.KIND.slot()::get);
    }

    /** @return which friend it is, as the data in force has it */
    Optional<PetSplit.Friend> friend() {
        return split().flatMap(found -> model().flatMap(found::friend));
    }

    /** @return whether it has been out long enough for a feeling to take it back */
    boolean settled() {
        return settleTicks <= 0;
    }

    /** Back into its pet: it goes up in smoke and leaves what it leaves. Server side. */
    public void dissolve() {
        if (!isAlive()) {
            return;
        }
        level().broadcastEntityEvent(this, POOF);
        playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, getSoundVolume(), getVoicePitch());
        if (level() instanceof ServerLevel server && shouldDropLoot()
                && server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            dropFromLootTable(server, damageSources().generic(), false);
        }
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !isAlive()) {
            return;
        }
        if (settleTicks > 0) {
            settleTicks--;
        }
        Optional<PetSplit> found = split();
        if (friend().isEmpty()) {
            // No data says what it is any more, or none ever did: there is nothing for it to leave.
            discard();
        } else if (--lifeTicks <= 0 || level().getDayTime() >= sunrise || petGone(found.orElseThrow())) {
            dissolve();
        }
    }

    private boolean petGone(PetSplit found) {
        Optional<AbstractPet> about = pet();
        if (about.isEmpty()) {
            // Gone for good once seen; a friend just loaded waits a little for its pet to be loaded as well.
            return petSeen || tickCount > found.graceTicks();
        }
        petSeen = true;
        return distanceToSqr(about.get()) > found.leashRange() * found.leashRange();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowPetGoal(this, 1.1D));
        goalSelector.addGoal(2, new StayNearStrollGoal(this, 0.8D));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** The table is its friend's, not its type's: a mob's own getter for it is final. */
    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean playerKill) {
        friend().ifPresent(found -> dropFromLootTable(level, found.lootTable(), params -> {
            params.withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, source.getEntity())
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, source.getDirectEntity());
            Player player = getLastHurtByPlayer();
            if (playerKill && player != null) {
                params.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck());
            }
            return params.create(LootContextParamSets.ENTITY);
        }, this::spawnAtLocation));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODEL, "");
        builder.define(ANIMATIONS, "");
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (split != null && pet != null) {
            output.store("Split", ResourceLocation.CODEC, split);
            output.store("Pet", UUIDUtil.CODEC, pet);
            output.putString("Model", entityData.get(MODEL));
            output.putInt("LifeTicks", lifeTicks);
            output.putLong("Sunrise", sunrise);
            output.putInt("SettleTicks", settleTicks);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Pet", UUIDUtil.CODEC).ifPresent(saved -> {
            pet = saved;
            split = input.read("Split", ResourceLocation.CODEC).orElse(null);
            lifeTicks = input.getIntOr("LifeTicks", 0);
            sunrise = input.getLongOr("Sunrise", 0L);
            settleTicks = input.getIntOr("SettleTicks", 0);
            input.getString("Model").map(ResourceLocation::tryParse)
                .ifPresent(model -> show(model, split().flatMap(found -> found.friend(model))));
        });
    }

    /** It goes when the rules above say, not because nobody is near. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
