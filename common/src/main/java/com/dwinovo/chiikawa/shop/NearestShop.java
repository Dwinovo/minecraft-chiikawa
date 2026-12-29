package com.dwinovo.chiikawa.shop;

import com.dwinovo.chiikawa.block.ShopBlockEntity;
import com.dwinovo.chiikawa.entity.AbstractPet;
import com.dwinovo.chiikawa.init.InitBlockEntities;
import com.dwinovo.chiikawa.init.InitMemory;
import java.util.Optional;
import net.minecraft.world.level.Level;

/**
 * The shop nearest a pet, as it is now: where the pet's places sensor last saw one, if a shop still stands there.
 * Whether the pet may walk that far, and whether the shop is of any use to it, is for whoever asks.
 */
public final class NearestShop {
    private NearestShop() {
    }

    public static Optional<ShopBlockEntity> of(AbstractPet pet) {
        Level level = pet.level();
        return pet.getBrain().getMemory(InitMemory.NEAREST_SHOP.get())
            .filter(level::isLoaded)
            .flatMap(pos -> level.getBlockEntity(pos, InitBlockEntities.SHOP.get()));
    }
}
