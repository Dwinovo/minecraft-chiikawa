package com.dwinovo.chiikawa.fleeting;

import com.dwinovo.chiikawa.data.PetSplitData;
import com.dwinovo.chiikawa.entity.PetCharacters;
import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * A character that splits into fleeting friends when it eats something (design 0.1.6, section 5), loaded from
 * {@code data/<namespace>/pet_split/<split>.json}: a file for each.
 *
 * @param character who splits, by the id of its entity type
 * @param food what it splits on eating, by item id
 * @param followDistance how far from the pet, in blocks, a friend is before it walks after it
 * @param leashRange how far from the pet, in blocks, a friend is before the pet is gone to it
 * @param graceTicks how long a friend just loaded waits for its pet to be loaded too
 * @param chance the chance, each time it eats it, that it splits
 * @param settleTicks how long a friend has been out before a feeling can take it back
 * @param friends who comes out, in the order they do
 */
public record PetSplit(ResourceLocation character, ResourceLocation food, double followDistance, double leashRange,
                       int graceTicks, float chance, int settleTicks, List<Friend> friends) {
    /**
     * One of those that come out.
     *
     * @param model its model and texture, by the name the pets' are found by
     * @param animations the character whose animations it moves by
     * @param mood what the pet shows that takes it back
     * @param lootTable what it leaves when it goes, however it goes
     * @param maxLifeTicks the longest it stays; it never stays past the next sunrise either
     */
    public record Friend(ResourceLocation model, ResourceLocation animations, PetReaction mood,
                         ResourceLocation lootTable, int maxLifeTicks) {
        static final Codec<Friend> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("model").forGetter(Friend::model),
            CHARACTER.fieldOf("animations").forGetter(Friend::animations),
            ExtraCodecs.validate(PetReaction.CODEC, mood -> mood == PetReaction.NONE
                ? DataResult.error(() -> "a pet never shows none") : DataResult.success(mood))
                .fieldOf("mood").forGetter(Friend::mood),
            ResourceLocation.CODEC.fieldOf("loot_table").forGetter(Friend::lootTable),
            ExtraCodecs.POSITIVE_INT.fieldOf("max_life_ticks").forGetter(Friend::maxLifeTicks)
        ).apply(instance, Friend::new));
    }

    private static final Codec<ResourceLocation> CHARACTER = ExtraCodecs.validate(ResourceLocation.CODEC, id -> PetCharacters.is(id)
        ? DataResult.success(id) : DataResult.error(() -> id + " is not a character"));

    public static final Codec<PetSplit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        CHARACTER.fieldOf("character").forGetter(PetSplit::character),
        ResourceLocation.CODEC.fieldOf("food").forGetter(PetSplit::food),
        Codec.doubleRange(0.0, 64.0).fieldOf("follow_distance").forGetter(PetSplit::followDistance),
        Codec.doubleRange(1.0, 128.0).fieldOf("leash_range").forGetter(PetSplit::leashRange),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("grace_ticks").forGetter(PetSplit::graceTicks),
        Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(PetSplit::chance),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("settle_ticks").forGetter(PetSplit::settleTicks),
        ExtraCodecs.validate(Friend.CODEC.listOf(), friends -> friends.isEmpty() || friends.size() > 16
            ? DataResult.error(() -> "between 1 and 16 friends come out, not " + friends.size())
            : DataResult.success(friends)).fieldOf("friends").forGetter(PetSplit::friends)
    ).apply(instance, PetSplit::new));

    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<PetSplit> KIND = DataKind
        .serverData("split", "pet_split", FileFormat.of(PetSplit.CODEC))
        .defaults(PetSplitData::all)
        .build();

    public PetSplit {
        friends = List.copyOf(friends);
    }

    /** @return the split of this character on eating this, the first by id if several say so */
    public static Optional<Map.Entry<ResourceLocation, PetSplit>> of(ResourceLocation character, ResourceLocation food) {
        return KIND.slot().all().entrySet().stream()
            .filter(entry -> entry.getValue().character.equals(character) && entry.getValue().food.equals(food))
            .findFirst();
    }

    /** @return the one of these friends with that model */
    public Optional<Friend> friend(ResourceLocation model) {
        return friends.stream().filter(friend -> friend.model().equals(model)).findFirst();
    }
}
