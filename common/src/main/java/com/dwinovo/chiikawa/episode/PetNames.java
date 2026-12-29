package com.dwinovo.chiikawa.episode;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;

/** How an episode's file names pets and items: by id or by {@code #tag}. */
final class PetNames {
    /** A list of names that is not empty. */
    static final Codec<List<ExtraCodecs.TagOrElementLocation>> CODEC =
        ExtraCodecs.nonEmptyList(ExtraCodecs.TAG_OR_ELEMENT_ID.listOf());

    private PetNames() {
    }

    static boolean names(ExtraCodecs.TagOrElementLocation entry, Holder<?> holder,
            ResourceKey<? extends Registry<?>> registry) {
        return entry.tag() ? tagged(holder, registry, entry) : holder.unwrapKey()
            .filter(key -> key.identifier().equals(entry.id())).isPresent();
    }

    /** @return whether any of the names names that kind of pet */
    static boolean anyNames(List<ExtraCodecs.TagOrElementLocation> names, Holder<?> type) {
        return names.stream().anyMatch(entry -> names(entry, type, Registries.ENTITY_TYPE));
    }

    @SuppressWarnings("unchecked")
    private static <T> boolean tagged(Holder<?> holder, ResourceKey<? extends Registry<?>> registry,
            ExtraCodecs.TagOrElementLocation entry) {
        return ((Holder<T>) holder).is(TagKey.create((ResourceKey<? extends Registry<T>>) registry, entry.id()));
    }
}
