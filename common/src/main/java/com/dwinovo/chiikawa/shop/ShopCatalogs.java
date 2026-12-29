package com.dwinovo.chiikawa.shop;

import com.dwinovo.chiikawa.data.ShopCatalogData;
import com.dwinovo.chiikawa.pack.DataKind;
import com.dwinovo.chiikawa.pack.FileFormat;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * The price lists currently loaded from data packs. Server-side only; replaced as a whole
 * on every data pack (re)load, so a shop always quotes what the pack says today.
 */
public final class ShopCatalogs {
    /** Where these are in a pack, how they are read and which are in force. */
    public static final DataKind<ShopCatalog> KIND = DataKind
        .serverData("shop", "shop_catalog", FileFormat.of(ShopCatalog.CODEC))
        .defaults(ShopCatalogData::all)
        .build();

    private ShopCatalogs() {
    }

    /** @return every loaded price list by id */
    public static Map<ResourceLocation, ShopCatalog> all() {
        return KIND.slot().all();
    }

    /**
     * @param id the price list a shop block names
     * @return that list, or an empty one — a shop whose list went missing deals in nothing
     *         rather than throwing every time a pet walks past it
     */
    public static ShopCatalog get(ResourceLocation id) {
        return KIND.slot().get(id).orElse(ShopCatalog.EMPTY);
    }
}
