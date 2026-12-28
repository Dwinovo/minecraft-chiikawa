package com.dwinovo.chiikawa.init;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.brain.errand.remark.RemarkRests;
import com.dwinovo.chiikawa.entity.brain.errand.rest.SubjectRests;
import com.dwinovo.chiikawa.entity.brain.errand.view.OwnerSeen;
import com.dwinovo.chiikawa.entity.brain.errand.view.Surroundings;
import com.dwinovo.chiikawa.episode.Encounter;
import com.dwinovo.chiikawa.platform.Services;
import com.dwinovo.chiikawa.task.FinishedSlip;
import com.dwinovo.chiikawa.whistle.WhistleHeard;
import com.dwinovo.chiikawa.voice.PetSpeech;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public final class InitMemory {
    /*
     * An id a save may hold stays registered, with its codec, for as long as a save of a build that wrote it may exist.
     * A save with a memory id nobody registered loads its pet with none of its memories (vanilla's Brain codec reads the
     * entries as one result), so a memory is retired from the pets by taking it out of AbstractPet.MEMORY_TYPES, where a
     * save's entry for it is dropped alone, and never by deleting its registration. A memory that has no codec is never
     * saved and may go. Nothing reads or writes the five below since 0.1.4, when the work sensor's WORK_SIGHTS, which is
     * not saved, replaced them: a pet has no place for them, and getMemory on one throws.
     *
     * A memory that is new gets no codec, so it is never saved and no save can come to hold an id a build does not know.
     * What has to outlast a save goes into the pet's own NBT, a world's saved data or the value of a memory that is already
     * saved.
     */
    public static final Supplier<MemoryModuleType<BlockPos>> HARVEST_POS =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "harvest_pos"),
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC))
        );

    public static final Supplier<MemoryModuleType<BlockPos>> PLANT_POS =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "plant_pos"),
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC))
        );

    public static final Supplier<MemoryModuleType<BlockPos>> CONTAINER_POS =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "container_pos"),
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC))
        );

    public static final Supplier<MemoryModuleType<BlockPos>> WEED_POS =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "weed_pos"),
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC))
        );

    public static final Supplier<MemoryModuleType<BlockPos>> MUSHROOM_POS =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "mushroom_pos"),
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC))
        );

    /**
     * The blocks of work the work sensor saw, for each errand done to blocks, nearest first: the first is the one it
     * chose. Not saved: the sensor sees them again when the pet is back; see {@link com.dwinovo.chiikawa.entity.brain.sensor.WorkSights}.
     */
    public static final Supplier<MemoryModuleType<Map<ResourceLocation, List<BlockPos>>>> WORK_SIGHTS =
        Services.REGISTRY.<MemoryModuleType<Map<ResourceLocation, List<BlockPos>>>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "work_sights"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    public static final Supplier<MemoryModuleType<net.minecraft.world.entity.item.ItemEntity>> PICKABLE_ITEM =
        Services.REGISTRY.<MemoryModuleType<net.minecraft.world.entity.item.ItemEntity>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "pickable_item"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** Signature of the music box selection the musician last started, so each selection plays once. */
    public static final Supplier<MemoryModuleType<String>> MUSICIAN_LAST_MUSIC_SIGNATURE =
        Services.REGISTRY.<MemoryModuleType<String>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "musician_last_music_signature"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /**
     * Present, with an expiry, after a musician's song would not start (the server's streams
     * all taken, or music turned off), so it waits a while rather than trying every tick.
     */
    public static final Supplier<MemoryModuleType<Unit>> MUSICIAN_RESTING =
        Services.REGISTRY.<MemoryModuleType<Unit>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "musician_resting"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** The track the musician last started, which a continuous playback mode follows on from. */
    public static final Supplier<MemoryModuleType<String>> MUSICIAN_NOW_PLAYING =
        Services.REGISTRY.<MemoryModuleType<String>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "musician_now_playing"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** The labor board nearest the pet. */
    public static final Supplier<MemoryModuleType<BlockPos>> NEAREST_BOARD =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "nearest_board"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** The shop nearest the pet. */
    public static final Supplier<MemoryModuleType<BlockPos>> NEAREST_SHOP =
        Services.REGISTRY.<MemoryModuleType<BlockPos>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "nearest_shop"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** Present, with an expiry, after the pet has bought something, so it does not buy the shop out. */
    public static final Supplier<MemoryModuleType<Unit>> SHOP_COOLDOWN =
        Services.REGISTRY.<MemoryModuleType<Unit>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "shop_cooldown"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** Present, with an expiry, after the pet failed to take a slip, so it does not retry at once. */
    public static final Supplier<MemoryModuleType<Unit>> TAKE_TASK_COOLDOWN =
        Services.REGISTRY.<MemoryModuleType<Unit>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "take_task_cooldown"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** The last slip the pet was paid for, and when. */
    public static final Supplier<MemoryModuleType<FinishedSlip>> LAST_FINISHED_SLIP =
        Services.REGISTRY.<MemoryModuleType<FinishedSlip>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "last_finished_slip"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /**
     * Present, with an expiry, while a pet is looking for a keepsake it misses; written by
     * {@code PetKeepsakeSensor} alone. Not saved: since when it has been gone is, with the pet.
     */
    public static final Supplier<MemoryModuleType<Unit>> KEEPSAKE_ON_MIND =
        Services.REGISTRY.<MemoryModuleType<Unit>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "keepsake_on_mind"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** A keepsake the pet misses that it sees lying. */
    public static final Supplier<MemoryModuleType<net.minecraft.world.entity.item.ItemEntity>> KEEPSAKE_SEEN =
        Services.REGISTRY.<MemoryModuleType<net.minecraft.world.entity.item.ItemEntity>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "keepsake_seen"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** An episode the pet means to set off with other pets, see {@link Encounter}. */
    public static final Supplier<MemoryModuleType<Encounter>> ENCOUNTER =
        Services.REGISTRY.<MemoryModuleType<Encounter>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "encounter"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** What the pet last said out loud and when; see {@link PetSpeech}. */
    public static final Supplier<MemoryModuleType<PetSpeech.Said>> LAST_SAID =
        Services.REGISTRY.<MemoryModuleType<PetSpeech.Said>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "last_said"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** Present, with an expiry, while a wild pet is curious about a whistle, see {@link WhistleHeard}. */
    public static final Supplier<MemoryModuleType<WhistleHeard>> WHISTLE_HEARD =
        Services.REGISTRY.<MemoryModuleType<WhistleHeard>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "whistle_heard"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /**
     * Present, with an expiry, after a pet took a photo or tried to, so it does not take
     * another straight away. Saved with the pet: half a day is longer than a game is kept open.
     */
    public static final Supplier<MemoryModuleType<Unit>> PHOTO_COOLDOWN =
        Services.REGISTRY.<MemoryModuleType<Unit>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "photo_cooldown"),
            () -> new MemoryModuleType<>(Optional.of(Unit.CODEC))
        );

    /**
     * Present, with an expiry, after a pet has given its owner a present, so it does not give
     * another straight away. Saved with the pet: a day is longer than a game is kept open.
     */
    public static final Supplier<MemoryModuleType<Unit>> GIFT_COOLDOWN =
        Services.REGISTRY.<MemoryModuleType<Unit>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "gift_cooldown"),
            () -> new MemoryModuleType<>(Optional.of(Unit.CODEC))
        );

    /** The biomes the pet has taken a photo in, so a new one is worth a photo of its own. */
    public static final Supplier<MemoryModuleType<List<ResourceLocation>>> PHOTOGRAPHED_BIOMES =
        Services.REGISTRY.<MemoryModuleType<List<ResourceLocation>>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "photographed_biomes"),
            () -> new MemoryModuleType<>(Optional.of(ResourceLocation.CODEC.listOf()))
        );

    /**
     * When each errand without a store of its own is done resting, in game time; see
     * {@code RestLedger}. Saved with the pet, so a rest goes on through a save.
     */
    public static final Supplier<MemoryModuleType<Map<ResourceLocation, Long>>> ERRAND_RESTS =
        Services.REGISTRY.<MemoryModuleType<Map<ResourceLocation, Long>>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "errand_rests"),
            () -> new MemoryModuleType<>(Optional.of(Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG)))
        );

    /** The things the pet has lately given up on, and until when it leaves them alone; not saved. */
    public static final Supplier<MemoryModuleType<SubjectRests>> SUBJECT_RESTS =
        Services.REGISTRY.<MemoryModuleType<SubjectRests>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "subject_rests"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** The remarks the pet has made and until when it leaves each alone; not saved. */
    public static final Supplier<MemoryModuleType<RemarkRests>> REMARK_RESTS =
        Services.REGISTRY.<MemoryModuleType<RemarkRests>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "remark_rests"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** What the pet sees within a few blocks of itself, as its sensor last looked; not saved. */
    public static final Supplier<MemoryModuleType<Surroundings>> SURROUNDINGS =
        Services.REGISTRY.<MemoryModuleType<Surroundings>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "surroundings"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    /** When the pet last had its owner near and last saw them come back from an absence; not saved. */
    public static final Supplier<MemoryModuleType<OwnerSeen>> OWNER_SEEN =
        Services.REGISTRY.<MemoryModuleType<OwnerSeen>>register(
            BuiltInRegistries.MEMORY_MODULE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "owner_seen"),
            () -> new MemoryModuleType<>(Optional.empty())
        );

    private InitMemory() {
    }

    public static void init() {
    }
}
