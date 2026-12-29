package com.dwinovo.chiikawa.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** How long a wild pet lingers: what is made of the file, and that a wrong one leaves every pet where it is. */
class WildSettingsTest {
    @Test
    void aFileThatIsMissingOrWrongIsNotGuessedAt() {
        assertEquals(Optional.of(new WildSettings(100)),
            WildSettingsLoader.load(Map.of(WildSettingsLoader.FILE, JsonParser.parseString("{ \"linger_ticks\": 100 }"))));
        assertTrue(WildSettingsLoader.load(Map.of()).isEmpty());
        for (String broken : new String[] {"{}", "{ \"linger_ticks\": 0 }", "{ \"linger_ticks\": \"long\" }"}) {
            assertTrue(WildSettingsLoader.load(Map.of(WildSettingsLoader.FILE, JsonParser.parseString(broken))).isEmpty(),
                broken);
        }
    }
}
