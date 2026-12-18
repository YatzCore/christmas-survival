package com.christmassurvival.advancement;

import com.christmassurvival.registry.ModCriteriaTriggers;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AdvancementTreeValidationTest {

    @Test
    void allWinterAndKarmaAdvancementsHaveValidParentsTriggersAndTranslations() throws IOException {
        Path advRoot = Path.of("src/main/resources/data/christmassurvival/advancement");
        JsonObject en = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/christmassurvival/lang/en_us.json"))).getAsJsonObject();
        JsonObject ru = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/christmassurvival/lang/ru_ru.json"))).getAsJsonObject();

        Map<String, String> parents = new HashMap<>();
        int count = 0;

        for (String tab : new String[]{"hearth", "frost", "sports", "traditions", "karma"}) {
            Path dir = advRoot.resolve(tab);
            assertTrue(Files.isDirectory(dir), "Missing advancement tab folder: " + dir);
            try (Stream<Path> walk = Files.walk(dir)) {
                for (Path p : walk.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).toList()) {
                    count++;
                    String id = "christmassurvival:" + tab + "/" + p.getFileName().toString().replace(".json", "");
                    JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();

                    if (obj.has("parent")) {
                        parents.put(id, obj.get("parent").getAsString());
                    } else {
                        parents.put(id, null);
                    }

                    JsonObject display = obj.getAsJsonObject("display");
                    assertNotNull(display, id + " missing display");
                    String titleKey = display.getAsJsonObject("title").get("translate").getAsString();
                    String descKey = display.getAsJsonObject("description").get("translate").getAsString();
                    assertTrue(en.has(titleKey) && !en.get(titleKey).getAsString().isBlank(), "Missing EN title: " + titleKey);
                    assertTrue(ru.has(titleKey) && !ru.get(titleKey).getAsString().isBlank(), "Missing RU title: " + titleKey);
                    assertTrue(en.has(descKey) && !en.get(descKey).getAsString().isBlank(), "Missing EN desc: " + descKey);
                    assertTrue(ru.has(descKey) && !ru.get(descKey).getAsString().isBlank(), "Missing RU desc: " + descKey);

                    JsonObject criteria = obj.getAsJsonObject("criteria");
                    assertNotNull(criteria, id + " missing criteria");
                    for (Map.Entry<String, JsonElement> entry : criteria.entrySet()) {
                        JsonObject crit = entry.getValue().getAsJsonObject();
                        if ("christmassurvival:winter_event".equals(crit.get("trigger").getAsString())) {
                            String ev = crit.getAsJsonObject("conditions").get("event").getAsString();
                            assertTrue(ModCriteriaTriggers.ALL_EVENT_IDS.contains(ev), id + " unknown event id: " + ev);
                        }
                    }
                }
            }
        }

        assertEquals(125, count, "Expected all 125 custom progressive advancements across 5 tabs");
        for (String id : parents.keySet()) {
            Set<String> seen = new HashSet<>();
            String cur = id;
            while (cur != null) {
                assertTrue(seen.add(cur), "Cycle detected at " + cur);
                assertTrue(parents.containsKey(cur), "Missing parent node: " + cur);
                cur = parents.get(cur);
            }
        }
    }
}
