package com.dwinovo.chiikawa.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dwinovo.chiikawa.pack.KindRead;
import com.dwinovo.chiikawa.testing.ItemComponents;
import com.google.gson.JsonParser;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What saves a pet: a file that names things there are none of still saves pets with the things there are. */
class GuardSettingsTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemComponents.bind();
    }

    @Test
    void anUnknownItemIsWarnedOfAndTheRestStillGuard() {
        KindRead<GuardSettings> read = GuardSettings.KIND.read(Map.of(GuardSettings.FILE, JsonParser.parseString("""
            { "guards": [
                { "item": "absent:charm" },
                { "item": "minecraft:poppy", "spent_into": "absent:husk" },
                { "item": "minecraft:dandelion", "spent_into": "minecraft:dead_bush" } ] }""")));
        GuardSettings settings = read.values().get(GuardSettings.FILE);

        assertEquals(2, read.warnings().size(), read.warnings()::toString);
        assertEquals(Optional.of(Items.DEAD_BUSH), leftBy(settings, Items.DANDELION));
        // What it turns into is not there to be had, so it is used up.
        assertEquals(Optional.empty(), leftBy(settings, Items.POPPY));
        assertTrue(settings.of(new ItemStack(Items.STICK)).isEmpty());
    }

    private static Optional<Item> leftBy(GuardSettings settings, Item guard) {
        return settings.of(new ItemStack(guard)).orElseThrow().spent().map(ItemStack::getItem);
    }
}
