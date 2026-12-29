package com.dwinovo.chiikawa.social;

import com.dwinovo.chiikawa.data.PetInteractionData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import java.util.SortedMap;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * The scenes currently loaded from data packs. Server-side only; replaced as a whole on
 * every data pack (re)load.
 */
public final class PetInteractions {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<PetInteraction> KIND = DataKind
        .serverData("social", "pet_interaction", FileFormat.of(PetInteraction.CODEC)
            .noting((id, interaction, context) -> unknownPets(interaction)))
        .defaults(PetInteractionData::all)
        .build();

    private PetInteractions() {
    }

    /** @return every loaded scene by id, in id order so which one a pet thinks of first does not depend on load order */
    public static SortedMap<ResourceLocation, PetInteraction> all() {
        return KIND.slot().all();
    }

    /** A scene naming a pet that does not exist is kept but warned about, since that part can never be played. */
    private static Stream<String> unknownPets(PetInteraction interaction) {
        return Stream.concat(interaction.initiators().stream(), interaction.partners().stream())
            .flatMap(side -> side.pets().stream())
            .filter(pet -> !pet.tag())
            .map(ExtraCodecs.TagOrElementLocation::id)
            .filter(pet -> !BuiltInRegistries.ENTITY_TYPE.containsKey(pet))
            .distinct()
            .map(pet -> "names unknown pet " + pet);
    }
}
