package com.dwinovo.chiikawa.pack;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The game starts: the kinds the mod declares can be put in an order to read them in. */
class DataKindsTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theKindsOfTheModHaveNoCircleAndNothingMissing() {
        // Building the sets is what happens at startup, and throws for either.
        assertDoesNotThrow(() -> DataKinds.SERVER);
        assertDoesNotThrow(() -> DataKinds.CLIENT);
    }
}
