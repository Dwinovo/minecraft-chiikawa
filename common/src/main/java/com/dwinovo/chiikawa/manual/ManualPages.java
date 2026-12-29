package com.dwinovo.chiikawa.manual;

import com.dwinovo.chiikawa.data.ManualData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import java.util.Comparator;
import java.util.List;

/**
 * The handbook's chapters (pages of the book) as the resource packs have them now, in reading order. Client side;
 * replaced whole on every resource reload.
 */
public final class ManualPages {
    /**
     * Where these are in a pack, how they are read and which are in force. A chapter that fails to parse is left out
     * with a message, and the rest of the book is still there to read.
     */
    public static final DataKind<ManualPage> KIND = DataKind
        .clientResources("manual", "manual", FileFormat.of(ManualPage.CODEC))
        .defaults(ManualData::all)
        .build();

    private static volatile List<ManualPage> pages = List.of();

    static {
        // By order, and chapters of the same order by id, which is how the values come.
        KIND.slot().onReplace(chapters -> pages = chapters.values().stream()
            .sorted(Comparator.comparingInt(ManualPage::order))
            .toList());
    }

    private ManualPages() {
    }

    /** @return every chapter, in reading order */
    public static List<ManualPage> all() {
        return pages;
    }
}
