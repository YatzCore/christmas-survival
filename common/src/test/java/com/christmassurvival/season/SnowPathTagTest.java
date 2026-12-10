package com.christmassurvival.season;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SnowPathTagTest {
    @Test
    void pathAndFarmlandAreListedWithoutReplacing() throws Exception {
        try (InputStream in = SnowPathTagTest.class.getResourceAsStream(
                "/data/minecraft/tags/block/snow_layer_can_survive_on.json")) {
            assertNotNull(in, "snow_layer_can_survive_on tag file is missing");
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(json.get("replace").getAsBoolean(), "must not replace vanilla entries");
            JsonArray values = json.getAsJsonArray("values");
            Set<String> ids = new HashSet<>();
            values.forEach(v -> ids.add(v.getAsString()));
            assertEquals(Set.of("minecraft:dirt_path", "minecraft:farmland"), ids);
        }
    }
}
