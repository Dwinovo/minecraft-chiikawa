package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.utils.ModCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;

/**
 * A role of an episode: who may play it, and what the episode has of the pet that does.
 *
 * @param cast the pets that may play it, in order of preference: each entry is pets liked equally well, by entity type id
 *             or {@code #tag}, and a pet of an earlier entry is taken before one of a later
 * @param conditions what a pet has to be to be cast
 * @param bound whether the pet is taken into the episode: it is asked, has to be free, and plays it until it is over. A
 *              pet in a role that is not bound is not asked and carries on as it is; the episode only needs it to go on
 *              meeting the conditions
 * @param priority how much playing the role matters to the pet, as an errand's priority; a role that is not bound has none
 */
public record EpisodeRole(List<List<ExtraCodecs.TagOrElementLocation>> cast, List<RoleCondition> conditions, boolean bound,
        int priority) {
    public static final Codec<EpisodeRole> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ExtraCodecs.nonEmptyList(PetNames.CODEC.listOf()).fieldOf("cast").forGetter(EpisodeRole::cast),
        ModCodecs.strictOptionalField(RoleCondition.CODEC.listOf(), "conditions", List.of()).forGetter(EpisodeRole::conditions),
        ModCodecs.strictOptionalField(Codec.BOOL, "bound", true).forGetter(EpisodeRole::bound),
        ModCodecs.strictOptionalField(ExtraCodecs.NON_NEGATIVE_INT, "priority", 0).forGetter(EpisodeRole::priority)
    ).apply(instance, EpisodeRole::new));

    public EpisodeRole {
        cast = cast.stream().map(List::copyOf).toList();
        conditions = List.copyOf(conditions);
    }

    /**
     * @param type a pet's entity type
     * @return where that kind of pet stands among those who may play it, lower being preferred; empty if it never does
     */
    public OptionalInt rank(Holder<EntityType<?>> type) {
        for (int i = 0; i < cast.size(); i++) {
            if (PetNames.anyNames(cast.get(i), type)) {
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }
}
