package com.dwinovo.chiikawa.init;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.item.BagItem;
import com.dwinovo.chiikawa.item.ChiikawaWeapon;
import com.dwinovo.chiikawa.item.HachiwareWeapon;
import com.dwinovo.chiikawa.item.DescribedItem;
import com.dwinovo.chiikawa.item.FilmItem;
import com.dwinovo.chiikawa.item.HandbookItem;
import com.dwinovo.chiikawa.item.LaborBoardItem;
import com.dwinovo.chiikawa.item.MusicBoxItem;
import com.dwinovo.chiikawa.item.PetBellItem;
import com.dwinovo.chiikawa.item.PetDollItem;
import com.dwinovo.chiikawa.item.RakkoSword;
import com.dwinovo.chiikawa.item.UsagiWeapon;
import com.dwinovo.chiikawa.item.WhistleCandyItem;
import com.dwinovo.chiikawa.platform.Services;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public final class InitItems {
    public static final Supplier<SpawnEggItem> USAGI_SPAWN_EGG =
        registerSpawnEgg("usagi_spawn_egg", InitEntity.USAGI_PET, 0xf28907, 0xF2CB07);
    public static final Supplier<SpawnEggItem> HACHIWARE_SPAWN_EGG =
        registerSpawnEgg("hachiware_spawn_egg", InitEntity.HACHIWARE_PET, 0x00FFFF, 0x89cff0);
    public static final Supplier<SpawnEggItem> CHIIKAWA_SPAWN_EGG =
        registerSpawnEgg("chiikawa_spawn_egg", InitEntity.CHIIKAWA_PET, 0xE7CCCC, 0xEDE8DC);
    public static final Supplier<SpawnEggItem> SHISA_SPAWN_EGG =
        registerSpawnEgg("shisa_spawn_egg", InitEntity.SHISA_PET, 0xFFA500, 0xDFFF00);
    public static final Supplier<SpawnEggItem> MOMONGA_SPAWN_EGG =
        registerSpawnEgg("momonga_spawn_egg", InitEntity.MOMONGA_PET, 0x0ABAB5, 0x00008B);
    public static final Supplier<SpawnEggItem> KURIMANJU_SPAWN_EGG =
        registerSpawnEgg("kurimanju_spawn_egg", InitEntity.KURIMANJU_PET, 0xdac24e, 0xda8b4e);
    public static final Supplier<SpawnEggItem> RAKKO_SPAWN_EGG =
        registerSpawnEgg("rakko_spawn_egg", InitEntity.RAKKO_PET, 0xeaffd0, 0xeaeaea);
    public static final Supplier<SpawnEggItem> FURUHONYA_SPAWN_EGG =
        registerSpawnEgg("furuhonya_spawn_egg", InitEntity.FURUHONYA_PET, 0x6b4423, 0xc8a165);
    public static final Supplier<Item> USAGI_WEAPON =
        registerItem("usagi_weapon", UsagiWeapon::new);
    public static final Supplier<Item> HACHIWARE_WEAPON =
        registerItem("hachiware_weapon", HachiwareWeapon::new);
    public static final Supplier<Item> CHIIKAWA_WEAPON =
        registerItem("chiikawa_weapon", ChiikawaWeapon::new);
    public static final Supplier<Item> RAKKO_SWORD =
        registerItem("rakko_sword", RakkoSword::new);
    public static final Supplier<Item> MUSIC_BOX =
        registerItem("music_box", MusicBoxItem::new);
    public static final Supplier<BlockItem> LABOR_BOARD =
        registerItem("labor_board", properties -> new LaborBoardItem(InitBlocks.LABOR_BOARD.get(), properties.useBlockDescriptionPrefix()));
    public static final Supplier<BlockItem> SHOP =
        registerItem("shop", properties -> new BlockItem(InitBlocks.SHOP.get(), properties.useBlockDescriptionPrefix()));
    public static final Supplier<BlockItem> EXAM_DESK =
        registerItem("exam_desk", properties -> new BlockItem(InitBlocks.EXAM_DESK.get(), properties.useBlockDescriptionPrefix()));

    public static final Supplier<Item> SIMPLE_DISH =
        registerItem("simple_dish", DescribedItem::new);

    /** Read before a weeding licence exam: the pet's odds go up, and the book is spent on the exam. */
    public static final Supplier<Item> WEEDING_BOOK =
        registerItem("weeding_book", properties -> new DescribedItem(properties.stacksTo(16)));

    public static final Supplier<Item> PET_BELL =
        registerItem("pet_bell", PetBellItem::new);

    /**
     * Saves a pet that has it in its backpack from death, once, see {@code PetGuards}. It is what a ribbon cookie leaves,
     * and glints as vanilla's enchanted golden apple does.
     */
    public static final Supplier<Item> BLUE_RIBBON =
        registerItem("blue_ribbon", properties -> new DescribedItem(properties.stacksTo(1)
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));
    /** What a blue ribbon is once it has saved a pet: a thing to remember it by. */
    public static final Supplier<Item> SPENT_BLUE_RIBBON =
        registerItem("spent_blue_ribbon", DescribedItem::new);
    /** A cookie in a bag tied with a blue ribbon: eating it leaves the ribbon, as a stew leaves its bowl. */
    public static final Supplier<Item> RIBBON_COOKIE =
        registerItem("ribbon_cookie", properties -> new Item(properties.stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())
            .usingConvertsTo(BLUE_RIBBON.get())));

    /** A frozen treat on a stick: a snack to whoever eats it, and see {@code PetSplit} for what else it does. */
    public static final Supplier<Item> ICE_POP =
        registerItem("ice_pop", properties -> new Item(properties
            .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));

    /** Hold to blow: the pets nearby take the order it is set to; sneak-use to change the order. */
    public static final Supplier<Item> WHISTLE_CANDY =
        registerItem("whistle_candy", properties -> new WhistleCandyItem(properties.stacksTo(64)));

    /** Hachiware's camera: kept in its backpack with film, it takes photos of its own accord. */
    public static final Supplier<Item> CAMERA =
        registerItem("camera", properties -> new DescribedItem(properties.stacksTo(1)));
    /** What photos are taken on, and once a roll has some on it, the album of them: use it to look. */
    public static final Supplier<Item> FILM =
        registerItem("film", FilmItem::new);

    public static final Supplier<Item> BACKPACK =
        registerItem("backpack", properties -> new BagItem(properties, BagItem.Wear.ON_BACK));
    public static final Supplier<Item> BEAR_POUCH =
        registerItem("bear_pouch", properties -> new BagItem(properties, BagItem.Wear.SLUNG));
    public static final Supplier<Item> WHALE_POUCH =
        registerItem("whale_pouch", properties -> new BagItem(properties, BagItem.Wear.SLUNG));
    public static final Supplier<Item> STAR_POUCH =
        registerItem("star_pouch", properties -> new BagItem(properties, BagItem.Wear.SLUNG));
    public static final Supplier<Item> HANDBOOK =
        registerItem("handbook", HandbookItem::new);
    /**
     * Everything drawn from a Bedrock model of its own, by {@code PropRenderer}: the bags,
     * the labor board, the shop, the exam desk, the handbook, the camera and the pets' weapons. Each loader gives these their built-in item
     * renderer, and their item models are generated from this list.
     */
    public static final List<Supplier<? extends Item>> PROPS =
        List.of(BACKPACK, BEAR_POUCH, WHALE_POUCH, STAR_POUCH, LABOR_BOARD, SHOP, EXAM_DESK, HANDBOOK, CAMERA,
            CHIIKAWA_WEAPON, HACHIWARE_WEAPON, USAGI_WEAPON, RAKKO_SWORD);
    /**
     * The props that are the pets' weapons: swords, held as vanilla holds its swords and worn
     * out by use. Named here rather than told from the items, since what an item is — a
     * tool, how long it lasts — is only bound to it once a world's data is loaded, and their
     * item models are generated before any is.
     */
    public static final List<Supplier<? extends Item>> WEAPONS =
        List.of(CHIIKAWA_WEAPON, HACHIWARE_WEAPON, USAGI_WEAPON, RAKKO_SWORD);

    public static final Supplier<Item> USAGI_DOLL =
        registerItem("usagi_doll", properties -> new PetDollItem(properties, InitEntity.USAGI_PET));
    public static final Supplier<Item> HACHIWARE_DOLL =
        registerItem("hachiware_doll", properties -> new PetDollItem(properties, InitEntity.HACHIWARE_PET));
    public static final Supplier<Item> CHIIKAWA_DOLL =
        registerItem("chiikawa_doll", properties -> new PetDollItem(properties, InitEntity.CHIIKAWA_PET));
    public static final Supplier<Item> SHISA_DOLL =
        registerItem("shisa_doll", properties -> new PetDollItem(properties, InitEntity.SHISA_PET));
    public static final Supplier<Item> MOMONGA_DOLL =
        registerItem("momonga_doll", properties -> new PetDollItem(properties, InitEntity.MOMONGA_PET));
    public static final Supplier<Item> KURIMANJU_DOLL =
        registerItem("kurimanju_doll", properties -> new PetDollItem(properties, InitEntity.KURIMANJU_PET));
    public static final Supplier<Item> RAKKO_DOLL =
        registerItem("rakko_doll", properties -> new PetDollItem(properties, InitEntity.RAKKO_PET));
    public static final Supplier<Item> FURUHONYA_DOLL =
        registerItem("furuhonya_doll", properties -> new PetDollItem(properties, InitEntity.FURUHONYA_PET));

    private InitItems() {
    }

    public static void init() {
    }

    private static Supplier<SpawnEggItem> registerSpawnEgg(
        String name,
        Supplier<? extends EntityType<? extends Mob>> type,
        int primaryColor,
        int secondaryColor
    ) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Services.REGISTRY.<SpawnEggItem>register(
            BuiltInRegistries.ITEM,
            id,
            () -> new SpawnEggItem(new Item.Properties().setId(key).spawns(type.get())
                .dispensed(DispenseBehaviorIds.SPAWN_EGG))
        );
    }

    private static <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> factory) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Services.REGISTRY.<T>register(
            BuiltInRegistries.ITEM,
            id,
            () -> factory.apply(new Item.Properties().setId(key))
        );
    }
}
