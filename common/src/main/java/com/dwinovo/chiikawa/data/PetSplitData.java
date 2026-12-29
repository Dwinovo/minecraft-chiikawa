package com.dwinovo.chiikawa.data;

import com.dwinovo.chiikawa.Constants;
import com.dwinovo.chiikawa.entity.PetCharacters;
import com.dwinovo.chiikawa.entity.anim.PetReaction;
import com.dwinovo.chiikawa.fleeting.PetSplit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The generated splits (0.1.6 design, section 5): a Hachiware that eats an ice pop may have four friends come out of it,
 * each the colour of a feeling, and each leaves a dye of its colour when it goes. Named by ids alone, so that it can be
 * asked before the game is up.
 */
public final class PetSplitData {
    public static final ResourceLocation HACHIWARE = id("hachiware");

    /** A day: what keeps a friend that never sees the sunrise, in a world whose sun is stopped. */
    private static final int MAX_LIFE = 24000;
    /** Near enough to be at its heels. */
    private static final double FOLLOW_DISTANCE = 3.0;
    /** Further than a pet runs off in the moment it takes a friend to catch up. */
    private static final double LEASH_RANGE = 24.0;
    /** A few seconds for the pet's chunk to be read after the friend's. */
    private static final int GRACE = 100;

    /** Now and then: most ice pops are only a snack. */
    private static final float CHANCE = 0.2F;
    /** Long enough for what came with the food, a taming's joy, to be over before a friend can be taken back. */
    private static final int SETTLE = 40;

    /** The friends of the Hachiware split: the colour of each is the dye it leaves. */
    private static final List<Colour> FEELINGS = List.of(
        new Colour("hachiware_joy", PetReaction.HAPPY, "yellow_dye"),
        new Colour("hachiware_anger", PetReaction.ANGRY, "red_dye"),
        new Colour("hachiware_sorrow", PetReaction.HURT, "light_blue_dye"),
        new Colour("hachiware_fun", PetReaction.PLAYFUL, "lime_dye"));

    private record Colour(String name, PetReaction mood, String dye) {
    }

    private PetSplitData() {
    }

    /** @return splits by id */
    public static Map<ResourceLocation, PetSplit> all() {
        return Map.of(HACHIWARE, new PetSplit(PetCharacters.HACHIWARE, id("ice_pop"), FOLLOW_DISTANCE, LEASH_RANGE,
            GRACE, CHANCE, SETTLE, FEELINGS.stream().map(colour -> new PetSplit.Friend(id(colour.name()), PetCharacters.HACHIWARE,
                colour.mood(), lootTable(colour), MAX_LIFE)).toList()));
    }

    /** @return the one item each friend's loot table gives, by that table: what the loot tables are generated from */
    static Map<ResourceKey<LootTable>, ResourceLocation> drops() {
        Map<ResourceKey<LootTable>, ResourceLocation> drops = new LinkedHashMap<>();
        FEELINGS.forEach(colour -> drops.put(lootTable(colour), ResourceLocation.withDefaultNamespace(colour.dye())));
        return drops;
    }

    private static ResourceKey<LootTable> lootTable(Colour colour) {
        return ResourceKey.create(Registries.LOOT_TABLE, id("entities/fleeting_friend/" + colour.name()));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, path);
    }
}
