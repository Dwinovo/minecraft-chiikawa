package com.dwinovo.chiikawa.voice;

import com.dwinovo.chiikawa.data.PetVoiceData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/**
 * The voices currently loaded from data packs, by entity type id. Server-side only;
 * replaced as a whole on every data pack (re)load.
 */
public final class PetVoices {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<PetVoice> KIND = DataKind
        .serverData("voice", "pet_voice", FileFormat.of(PetVoice.CODEC))
        .defaults(PetVoiceData::all)
        .build();

    private PetVoices() {
    }

    /**
     * @param type a pet entity type
     * @return its loaded voice, or {@link PetVoice#SILENT} if none was loaded
     */
    public static PetVoice of(EntityType<?> type) {
        return get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    static PetVoice get(ResourceLocation entityId) {
        return KIND.slot().get(entityId).orElse(PetVoice.SILENT);
    }
}
