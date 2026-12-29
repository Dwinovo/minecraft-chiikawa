package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.init.InitBlocks;
import com.dwinovo.chiikawa.init.InitEntity;
import com.dwinovo.chiikawa.init.InitItems;
import com.dwinovo.chiikawa.init.InitTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class TagData {
    private TagData() {
    }

    // Cross-loader "seeds" convention tag (Fabric/NeoForge common tags). Pulling it
    // into our plant-crops tag means farming mods that tag their seeds the standard
    // way are recognised with no per-mod work. Optional so datagen never fails if
    // nothing populates it.
    private static final TagKey<Item> C_SEEDS =
        TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "seeds"));

    // 26.2 no longer names the small flowers in ItemTags; the tag itself is still vanilla's.
    private static final TagKey<Item> SMALL_FLOWERS =
        TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("small_flowers"));

    public interface TagAppenderProvider<T> {
        TagAppender<T> tag(TagKey<T> key);
    }

    // 26.2 datagen adds tag entries by ResourceKey rather than by value on both loaders.
    private static ResourceKey<Block> key(Block block) {
        return block.builtInRegistryHolder().key();
    }

    private static ResourceKey<Item> key(Item item) {
        return item.builtInRegistryHolder().key();
    }

    private static ResourceKey<EntityType<?>> key(EntityType<?> type) {
        return type.builtInRegistryHolder().key();
    }

    public static void addBlockTags(TagAppenderProvider<Block> tags) {
        tags.tag(InitTag.ENTITY_HARVEST_CROPS)
            .add(key(Blocks.WHEAT), key(Blocks.POTATOES), key(Blocks.CARROTS), key(Blocks.BEETROOTS), key(Blocks.PUMPKIN), key(Blocks.MELON));
        tags.tag(InitTag.ENTITY_DELEVER_CONTAINER)
            .add(key(Blocks.CHEST), key(Blocks.TRAPPED_CHEST), key(Blocks.BARREL), key(Blocks.HOPPER));
        tags.tag(InitTag.ENTITY_WEEDS)
            .add(key(Blocks.SHORT_GRASS), key(Blocks.TALL_GRASS), key(Blocks.FERN), key(Blocks.LARGE_FERN));
        tags.tag(InitTag.ENTITY_MUSHROOMS)
            .add(key(Blocks.RED_MUSHROOM), key(Blocks.BROWN_MUSHROOM));
        tags.tag(BlockTags.MINEABLE_WITH_AXE)
            .add(key(InitBlocks.LABOR_BOARD.get()), key(InitBlocks.SHOP.get()), key(InitBlocks.EXAM_DESK.get()));
    }

    public static void addItemTags(TagAppenderProvider<Item> tags) {
        tags.tag(InitTag.ENTITY_FARMER_TOOLS)
            .add(key(Items.WOODEN_HOE), key(Items.STONE_HOE), key(Items.IRON_HOE), key(Items.GOLDEN_HOE), key(Items.DIAMOND_HOE), key(Items.NETHERITE_HOE));
        tags.tag(InitTag.ENTITY_FENCER_TOOLS)
            .add(key(Items.WOODEN_SWORD), key(Items.STONE_SWORD), key(Items.IRON_SWORD), key(Items.GOLDEN_SWORD), key(Items.DIAMOND_SWORD), key(Items.NETHERITE_SWORD))
            .add(key(InitItems.USAGI_WEAPON.get()))
            .add(key(InitItems.HACHIWARE_WEAPON.get()))
            .add(key(InitItems.CHIIKAWA_WEAPON.get()))
            .add(key(InitItems.RAKKO_SWORD.get()));
        tags.tag(InitTag.ENTITY_ARCHER_TOOLS)
            .add(key(Items.BOW));
        tags.tag(InitTag.ENTITY_MUSICIAN_TOOLS)
            .add(key(InitItems.MUSIC_BOX.get()));
        tags.tag(InitTag.ENTITY_TAME_FOODS)
            .add(key(Items.APPLE))
            .add(key(Items.BAKED_POTATO))
            .add(key(Items.BREAD))
            .add(key(Items.CARROT))
            .add(key(Items.COOKED_BEEF))
            .add(key(Items.COOKED_CHICKEN))
            .add(key(Items.COOKED_COD))
            .add(key(Items.COOKED_MUTTON))
            .add(key(Items.COOKED_PORKCHOP))
            .add(key(Items.COOKED_RABBIT))
            .add(key(Items.COOKED_SALMON))
            .add(key(Items.COOKIE))
            .add(key(Items.GLOW_BERRIES))
            .add(key(Items.GOLDEN_APPLE))
            .add(key(Items.GOLDEN_CARROT))
            .add(key(Items.HONEY_BOTTLE))
            .add(key(Items.MELON_SLICE))
            .add(key(Items.MUSHROOM_STEW))
            .add(key(Items.PUMPKIN_PIE))
            .add(key(Items.POTATO))
            .add(key(Items.BEETROOT))
            .add(key(Items.RABBIT_STEW))
            .add(key(Items.SWEET_BERRIES))
            .add(key(InitItems.RIBBON_COOKIE.get()))
            .add(key(InitItems.ICE_POP.get()));
        tags.tag(InitTag.ENTITY_PLANT_CROPS)
            .add(key(Items.MELON_SEEDS))
            .add(key(Items.PUMPKIN_SEEDS))
            .add(key(Items.WHEAT_SEEDS))
            .add(key(Items.BEETROOT_SEEDS))
            .add(key(Items.POTATO))
            .add(key(Items.CARROT))
            .addOptionalTag(C_SEEDS);
        tags.tag(InitTag.ENTITY_DELIVER_ITEMS)
            .add(key(Items.WHEAT))
            .add(key(Items.BEETROOT))
            .add(key(Items.POTATO))
            .add(key(Items.CARROT))
            .add(key(Items.MELON_SLICE))
            .add(key(Items.PUMPKIN));
        // Emeralds, as the villagers have it; a pack can make money of anything.
        tags.tag(InitTag.CURRENCY)
            .add(key(Items.EMERALD));
        // Something to share, starting with the hamburg steak Rakko treats the others to in
        // the series; the sweets it buys for itself are among them.
        tags.tag(InitTag.PET_TREATS)
            .add(key(Items.COOKED_BEEF))
            .add(key(Items.PUMPKIN_PIE))
            .add(key(Items.SWEET_BERRIES))
            .add(key(Items.COOKIE))
            .add(key(Items.BREAD))
            .add(key(Items.BAKED_POTATO));
        // Flowers are the little things a pet is glad to find, and picks up for it.
        tags.tag(InitTag.GIFT_FLOWERS)
            .addOptionalTag(SMALL_FLOWERS);
        tags.tag(InitTag.GIFT_FINDS)
            .addOptionalTag(InitTag.GIFT_FLOWERS);
        // Sweets, which Rakko gives its owner out of its bag; a pack can add to them.
        tags.tag(InitTag.SWEETS)
            .add(key(Items.CAKE), key(Items.COOKIE), key(Items.PUMPKIN_PIE), key(Items.HONEY_BOTTLE), key(Items.SWEET_BERRIES));
        // A pet does not give away what may save its life.
        tags.tag(InitTag.NEVER_GIFTED)
            .add(key(InitItems.BLUE_RIBBON.get()));
        tags.tag(InitTag.ENTITY_PICKABLE_ITEMS)
            .add(key(Items.WHEAT), key(Items.WHEAT_SEEDS))
            .add(key(Items.POTATO))
            .add(key(Items.CARROT))
            .add(key(Items.BEETROOT))
            .add(key(Items.MELON_SLICE))
            .add(key(Items.PUMPKIN))
            .addOptionalTag(InitTag.GIFT_FINDS);
    }

    public static void addEntityTags(TagAppenderProvider<EntityType<?>> tags) {
        // Creepers are in the list now. They are not something a pet with a sword walks
        // up to — a pet's reach is a block and a half, well inside the distance at which a
        // creeper starts swelling — but a pet has to be able to see one to keep away from
        // it, and an archer can answer one from outside the blast.
        tags.tag(InitTag.ENTITY_HOSTILE_ENTITY)
            .add(key(EntityTypes.BLAZE))
            .add(key(EntityTypes.BOGGED))
            .add(key(EntityTypes.BREEZE))
            .add(key(EntityTypes.CAVE_SPIDER))
            .add(key(EntityTypes.CREEPER))
            .add(key(EntityTypes.DROWNED))
            .add(key(EntityTypes.ENDERMITE))
            .add(key(EntityTypes.EVOKER))
            .add(key(EntityTypes.GUARDIAN))
            .add(key(EntityTypes.HOGLIN))
            .add(key(EntityTypes.HUSK))
            .add(key(EntityTypes.ILLUSIONER))
            .add(key(EntityTypes.MAGMA_CUBE))
            .add(key(EntityTypes.PHANTOM))
            .add(key(EntityTypes.PIGLIN))
            .add(key(EntityTypes.PIGLIN_BRUTE))
            .add(key(EntityTypes.PILLAGER))
            .add(key(EntityTypes.SILVERFISH))
            .add(key(EntityTypes.SKELETON))
            .add(key(EntityTypes.SLIME))
            .add(key(EntityTypes.SPIDER))
            .add(key(EntityTypes.STRAY))
            .add(key(EntityTypes.VEX))
            .add(key(EntityTypes.VINDICATOR))
            .add(key(EntityTypes.WITCH))
            .add(key(EntityTypes.WITHER_SKELETON))
            .add(key(EntityTypes.ZOGLIN))
            .add(key(EntityTypes.ZOMBIE))
            .add(key(EntityTypes.ZOMBIE_VILLAGER));
        tags.tag(InitTag.PETS)
            .add(key(InitEntity.USAGI_PET.get()), key(InitEntity.HACHIWARE_PET.get()), key(InitEntity.CHIIKAWA_PET.get()),
                key(InitEntity.SHISA_PET.get()), key(InitEntity.MOMONGA_PET.get()), key(InitEntity.KURIMANJU_PET.get()),
                key(InitEntity.RAKKO_PET.get()), key(InitEntity.FURUHONYA_PET.get()));
        tags.tag(InitTag.CREEPERS_AVOID)
            .add(key(InitEntity.HACHIWARE_PET.get()));
    }
}
