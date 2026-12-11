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

class SnowTagTest {
    @Test
    void snowloggedBlockIsListedInSnowTagWithoutReplacing() throws Exception {
        try (InputStream in = SnowTagTest.class.getResourceAsStream("/data/minecraft/tags/block/snow.json")) {
            assertNotNull(in, "minecraft:snow block tag file is missing");
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(json.get("replace").getAsBoolean(), "must not replace vanilla snow entries");
            JsonArray values = json.getAsJsonArray("values");
            Set<String> ids = new HashSet<>();
            values.forEach(v -> ids.add(v.getAsString()));
            assertTrue(ids.contains("christmassurvival:snowlogged_block"));
        }
    }
}
