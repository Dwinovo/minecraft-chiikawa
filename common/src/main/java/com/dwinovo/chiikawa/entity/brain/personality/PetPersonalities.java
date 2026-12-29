package com.dwinovo.chiikawa.entity.brain.personality;

import com.dwinovo.chiikawa.data.PersonalityData;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/**
 * The personalities currently loaded from data packs, by entity type id. Server-side
 * only; replaced as a whole on every data pack (re)load.
 */
public final class PetPersonalities {
    /**
     * Where these are in a pack, how they are read and which are in force. The file id is the pet's entity type id. A
     * file that fails to parse is skipped, so that pet falls back to {@link Personality#DEFAULT}; errand ids that no
     * errand file was read for are only warned about.
     */
    public static final DataKind<Personality> KIND = DataKind
        .serverData("personality", "pet_personality", FileFormat.of(Personality.CODEC).noting((id, personality, context) ->
            personality.errandIds().stream()
                .filter(errand -> !context.valuesOf(Errands.KIND).containsKey(errand))
                .sorted()
                .map(errand -> "weighs unknown errand " + errand)))
        .after(() -> Errands.KIND)
        .defaults(PersonalityData::all)
        .build();

    private PetPersonalities() {
    }

    /**
     * @param type a pet entity type
     * @return its loaded personality, or {@link Personality#DEFAULT} if none was loaded
     */
    public static Personality of(EntityType<?> type) {
        return get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    static Personality get(ResourceLocation entityId) {
        return KIND.slot().get(entityId).orElse(Personality.DEFAULT);
    }
}
