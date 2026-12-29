package com.dwinovo.chiikawa.pack;

import com.dwinovo.chiikawa.camera.CameraSettings;
import com.dwinovo.chiikawa.entity.GuardSettings;
import com.dwinovo.chiikawa.entity.brain.constraint.AnchorSettings;
import com.dwinovo.chiikawa.entity.brain.errand.Errands;
import com.dwinovo.chiikawa.entity.brain.errand.remark.PetRemarks;
import com.dwinovo.chiikawa.entity.brain.personality.PetPersonalities;
import com.dwinovo.chiikawa.entity.brain.sensor.SurroundingsSettings;
import com.dwinovo.chiikawa.entity.job.JobWork;
import com.dwinovo.chiikawa.episode.EpisodeDefinitions;
import com.dwinovo.chiikawa.fleeting.PetSplit;
import com.dwinovo.chiikawa.gifting.GiftingSettings;
import com.dwinovo.chiikawa.manual.ManualPages;
import com.dwinovo.chiikawa.qualification.Qualifications;
import com.dwinovo.chiikawa.shop.ShopCatalogs;
import com.dwinovo.chiikawa.spawn.PetSpawns;
import com.dwinovo.chiikawa.spawn.WildSettings;
import com.dwinovo.chiikawa.task.BoardLevels;
import com.dwinovo.chiikawa.task.PetTaskTypes;
import com.dwinovo.chiikawa.voice.PetVoices;
import com.dwinovo.chiikawa.whistle.WhistleSettings;
import java.util.List;
import net.minecraft.server.packs.PackType;

/** Every kind of data a pack holds, listed here and nowhere else: a new one is declared and added to the list. */
public final class DataKinds {
    private static final List<DataKind<?>> ALL = List.of(
        ShopCatalogs.KIND,
        WhistleSettings.KIND,
        CameraSettings.KIND,
        GiftingSettings.KIND,
        SurroundingsSettings.KIND,
        AnchorSettings.KIND,
        PetSpawns.KIND,
        WildSettings.KIND,
        GuardSettings.KIND,
        PetSplit.KIND,
        PetVoices.KIND,
        PetRemarks.KIND,
        PetTaskTypes.KIND,
        EpisodeDefinitions.KIND,
        Qualifications.KIND,
        Errands.KIND,
        PetPersonalities.KIND,
        JobWork.KIND,
        BoardLevels.KIND,
        ManualPages.KIND);

    /** The kinds that are server data. */
    public static final KindSet SERVER = KindSet.of(PackType.SERVER_DATA, ALL);

    /** The kinds that are client resources. */
    public static final KindSet CLIENT = KindSet.of(PackType.CLIENT_RESOURCES, ALL);

    private DataKinds() {
    }
}
