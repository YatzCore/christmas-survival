package com.christmassurvival.season;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SnowOnIceTagTest {
    private static JsonObject load(String path) throws Exception {
        try (InputStream in = SnowOnIceTagTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Set<String> values(JsonObject json) {
        Set<String> ids = new HashSet<>();
        json.getAsJsonArray("values").forEach(v -> ids.add(v.getAsString()));
        return ids;
    }

    @Test
    void iceNoLongerBlocksSnow() throws Exception {
        JsonObject json = load("/data/minecraft/tags/block/snow_layer_cannot_survive_on.json");
        assertTrue(json.get("replace").getAsBoolean(), "must replace the vanilla list");
        assertEquals(Set.of("minecraft:packed_ice", "minecraft:barrier"), values(json));
    }

    @Test
    void lakeIceIsInIceTag() throws Exception {
        JsonObject json = load("/data/minecraft/tags/block/ice.json");
        assertFalse(json.get("replace").getAsBoolean(), "must not replace vanilla entries");
        assertTrue(values(json).contains("christmassurvival:lake_ice"));
    }
}
