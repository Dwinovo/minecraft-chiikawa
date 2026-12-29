package com.dwinovo.chiikawa.episode;

import com.dwinovo.chiikawa.data.EpisodeData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import java.util.SortedMap;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * The episodes currently loaded from data packs. Server-side only; replaced as a whole on every data pack (re)load.
 */
public final class EpisodeDefinitions {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<EpisodeDefinition> KIND = DataKind
        .serverData("episode", "pet_episode", FileFormat.of(EpisodeDefinition.CODEC)
            .noting((id, definition, context) -> unknownPets(definition)))
        .defaults(EpisodeData::all)
        .build();

    private EpisodeDefinitions() {
    }

    /** @return every loaded episode by id, in id order so which one a pet thinks of first does not depend on load order */
    public static SortedMap<ResourceLocation, EpisodeDefinition> all() {
        return KIND.slot().all();
    }

    /** A role naming a pet that does not exist is kept but warned about, since that pet can never be cast. */
    private static Stream<String> unknownPets(EpisodeDefinition definition) {
        return definition.roles().values().stream()
            .flatMap(role -> role.cast().stream())
            .flatMap(java.util.List::stream)
            .filter(pet -> !pet.tag())
            .map(ExtraCodecs.TagOrElementLocation::id)
            .filter(pet -> !BuiltInRegistries.ENTITY_TYPE.containsKey(pet))
            .distinct()
            .map(pet -> "names unknown pet " + pet);
    }
}
