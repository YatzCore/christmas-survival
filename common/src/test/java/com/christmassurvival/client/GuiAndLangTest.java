package com.christmassurvival.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GuiAndLangTest {
    private static final List<String> CAPITALIZED_PREFIXES = List.of(
            "message.christmassurvival.pech_",
            "gui.christmassurvival.thermometer.",
            "screen.christmassurvival.ledger.",
            "gui.christmassurvival.pech.",
            "gui.christmassurvival.gift.",
            "gui.christmassurvival.controller."
    );

    private static final List<String> CAPITALIZED_EXACT_KEYS = List.of(
            "tooltip.christmassurvival.ice_fishing_rod.empty",
            "tooltip.christmassurvival.controller.locked"
    );

    @Test
    void guiAndTooltipTranslationsStartWithCapitalLettersInBothLanguages() throws IOException {
        for (String lang : List.of("en_us", "ru_ru")) {
            JsonObject entries = loadLang(lang);
            int checked = 0;

            for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                String key = entry.getKey();
                if (!matchesCapitalizedScope(key)) {
                    continue;
                }
                String value = entry.getValue().getAsString();
                assertFalse(value.isEmpty(), lang + " key must not be empty: " + key);
                int firstCodePoint = value.codePointAt(0);
                if (Character.isLetter(firstCodePoint)) {
                    assertTrue(Character.isUpperCase(firstCodePoint),
                            lang + " key '" + key + "' must start with an uppercase letter, got: " + value);
                }
                checked++;
            }

            assertTrue(checked > 20, "Expected at least 20 keys checked for " + lang);
        }
    }

    @Test
    void russianGiftActionButtonsFitWithinCompactButtonWidth() throws IOException {
        JsonObject ru = loadLang("ru_ru");
        assertCompact(ru, "gui.christmassurvival.gift.seal", 14);
        assertCompact(ru, "gui.christmassurvival.gift.trap_off", 14);
        assertCompact(ru, "gui.christmassurvival.gift.trap_on", 14);
    }

    @Test
    void ledgerHeaderWrapsWhenDeliveryAndPhaseDoNotFitOnOneRow() {
        assertTrue(SantasLedgerScreen.fitsOnOneRow(135, 125, 286));
        assertFalse(SantasLedgerScreen.fitsOnOneRow(150, 140, 286));
    }

    private static void assertCompact(JsonObject lang, String key, int maxLength) {
        assertTrue(lang.has(key), "Missing key: " + key);
        String value = lang.get(key).getAsString();
        assertTrue(value.length() <= maxLength,
                "Expected '" + key + "' length <= " + maxLength + " to fit 86px button, got " + value.length() + ": " + value);
    }

    private static boolean matchesCapitalizedScope(String key) {
        if (CAPITALIZED_EXACT_KEYS.contains(key)) {
            return true;
        }
        for (String prefix : CAPITALIZED_PREFIXES) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject loadLang(String lang) throws IOException {
        String resource = "/assets/christmassurvival/lang/" + lang + ".json";
        try (InputStream in = GuiAndLangTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, "Missing lang resource: " + resource);
            try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}
