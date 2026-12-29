package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.beat.Beat;
import com.dwinovo.chiikawa.beat.PartPlayer;
import com.dwinovo.chiikawa.utils.ModCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;

/**
 * What one role does in one stage, any of it left out: it walks up to another, it carries on in its own way for as long
 * as the stage lasts, and it does what the parts say.
 *
 * @param approach whom it walks up to
 * @param acting how it carries on; the first entry that is for the pet's kind is the one it plays
 * @param parts what it does to the world, in order
 */
public record RoleAction(Optional<Approach> approach, List<Acting> acting, List<EpisodePart> parts) {
    public static final Codec<RoleAction> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ModCodecs.strictOptionalField(Approach.CODEC, "approach").forGetter(RoleAction::approach),
        ModCodecs.strictOptionalField(Acting.CODEC.listOf(), "acting", List.of()).forGetter(RoleAction::acting),
        ModCodecs.strictOptionalField(EpisodePart.CODEC.listOf(), "parts", List.of()).forGetter(RoleAction::parts)
    ).apply(instance, RoleAction::new));

    /** A role with nothing to do in a stage: it stays where it is. */
    public static final RoleAction NONE = new RoleAction(Optional.empty(), List.of(), List.of());

    public RoleAction {
        acting = List.copyOf(acting);
        parts = List.copyOf(parts);
    }

    /** @return how a pet of that kind carries on, if it does anything */
    public Optional<Acting> actingOf(Holder<EntityType<?>> type) {
        return acting.stream().filter(entry -> entry.isFor(type)).findFirst();
    }

    /**
     * @param to the role walked up to
     * @param distance how close, in blocks, the walk takes the pet
     */
    public record Approach(String to, int distance) {
        public static final Codec<Approach> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("to").forGetter(Approach::to),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("distance").forGetter(Approach::distance)
        ).apply(instance, Approach::new));
    }

    /**
     * How a pet carries on: the pose it holds while the stage lasts, and its beats — one as it begins, one now and then
     * while it is at it, and one as it is over.
     *
     * @param pets the pets that carry on so, by entity type id or {@code #tag}; left out for every pet
     * @param pose what it holds for as long as the stage lasts; a pet without that animation simply stands there
     * @param begin what it does as the stage begins
     * @param nowAndThen what it does over and over while it lasts
     * @param end what it does as it is over
     */
    public record Acting(Optional<List<ExtraCodecs.TagOrElementLocation>> pets, Optional<String> pose, Optional<Beat> begin,
            Optional<Beat.Recurring> nowAndThen, Optional<Beat> end) implements PartPlayer.Script {
        public static final Codec<Acting> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ModCodecs.strictOptionalField(PetNames.CODEC, "pets").forGetter(Acting::pets),
            ModCodecs.strictOptionalField(Codec.STRING, "pose").forGetter(Acting::pose),
            ModCodecs.strictOptionalField(Beat.CODEC, "begin").forGetter(Acting::begin),
            ModCodecs.strictOptionalField(Beat.Recurring.CODEC, "now_and_then").forGetter(Acting::nowAndThen),
            ModCodecs.strictOptionalField(Beat.CODEC, "end").forGetter(Acting::end)
        ).apply(instance, Acting::new));

        public Acting {
            pets = pets.map(List::copyOf);
        }

        /** Whether this is how a pet of that kind carries on. */
        public boolean isFor(Holder<EntityType<?>> type) {
            return pets.map(names -> PetNames.anyNames(names, type)).orElse(true);
        }
    }
}
