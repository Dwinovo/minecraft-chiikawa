package com.dwinovo.chiikawa.entity.brain.errand.remark;

import com.dwinovo.chiikawa.data.PetRemarkData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * The remarks currently loaded from data packs, by id. Server-side only; replaced as a whole on every data pack
 * (re)load.
 */
public final class PetRemarks {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<PetRemark> KIND = DataKind
        .serverData("remark", "pet_remark", FileFormat.of(PetRemark.CODEC))
        .defaults(PetRemarkData::all)
        .build();

    private PetRemarks() {
    }

    /** @return every remark, by id */
    public static Map<ResourceLocation, PetRemark> all() {
        return KIND.slot().all();
    }
}
