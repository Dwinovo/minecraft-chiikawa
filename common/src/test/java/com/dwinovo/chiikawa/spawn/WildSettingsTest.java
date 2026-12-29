package com.dwinovo.chiikawa.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** How long a wild pet lingers: what is made of the file, and that a wrong one leaves every pet where it is. */
class WildSettingsTest {
    @Test
    void aFileThatIsMissingOrWrongIsNotGuessedAt() {
        assertEquals(Optional.of(new WildSettings(100)),
            read(Map.of(WildSettings.FILE, JsonParser.parseString("{ \"linger_ticks\": 100 }"))));
        assertTrue(read(Map.of()).isEmpty());
        for (String broken : new String[] {"{}", "{ \"linger_ticks\": 0 }", "{ \"linger_ticks\": \"long\" }"}) {
            assertTrue(read(Map.of(WildSettings.FILE, JsonParser.parseString(broken))).isEmpty(),
                broken);
        }
    }

    /** @return the value those files give, if they give one */
    private static Optional<WildSettings> read(Map<ResourceLocation, JsonElement> files) {
        return WildSettings.KIND.read(files).values().values().stream().findFirst();
    }
}
