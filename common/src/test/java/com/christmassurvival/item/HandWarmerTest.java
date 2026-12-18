package com.christmassurvival.item;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HandWarmerTest {

    @Test
    void durationFormattingMatchesMinutesAndSeconds() {
        assertEquals("10m 00s", HandWarmerItem.formatDuration(HandWarmerItem.MAX_WARM_TICKS));
        assertEquals("5m 00s", HandWarmerItem.formatDuration(HandWarmerItem.COAL_REFILL_TICKS));
        assertEquals("45s", HandWarmerItem.formatDuration(900));
        assertEquals("1s", HandWarmerItem.formatDuration(1));
    }

    @Test
    void handWarmerAssetsRecipeAndTranslationsExistInEnAndRu() throws IOException {
        Path assets = Path.of("src/main/resources/assets/christmassurvival");
        assertTrue(Files.exists(assets.resolve("textures/item/hand_warmer.png")));
        assertTrue(Files.exists(assets.resolve("textures/item/hand_warmer_warm.png")));
        assertTrue(Files.exists(assets.resolve("models/item/hand_warmer.json")));
        assertTrue(Files.exists(assets.resolve("models/item/hand_warmer_warm.json")));
        assertTrue(Files.exists(Path.of("src/main/resources/data/christmassurvival/recipe/hand_warmer.json")));

        JsonObject en = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
        JsonObject ru = JsonParser.parseString(Files.readString(assets.resolve("lang/ru_ru.json"))).getAsJsonObject();
        for (String key : List.of(
                "item.christmassurvival.hand_warmer",
                "tooltip.christmassurvival.hand_warmer.warm",
                "tooltip.christmassurvival.hand_warmer.passive",
                "tooltip.christmassurvival.hand_warmer.cold",
                "tooltip.christmassurvival.hand_warmer.refill",
                "message.christmassurvival.hand_warmer_refilled",
                "message.christmassurvival.hand_warmer_full",
                "message.christmassurvival.hand_warmer_no_fuel",
                "message.christmassurvival.hand_warmer_cooled"
        )) {
            assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "Missing EN key: " + key);
            assertTrue(ru.has(key) && !ru.get(key).getAsString().isBlank(), "Missing RU key: " + key);
        }
    }
}
