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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AdvancementTreeValidationTest {

    private static Set<String> loadRegisteredModItemIds() throws IOException {
        Set<String> ids = new HashSet<>();
        Path fabricReg = Path.of("../fabric/src/main/java/com/christmassurvival/fabric/ChristmasSurvivalFabric.java");
        if (Files.exists(fabricReg)) {
            String src = Files.readString(fabricReg);
            for (String regex : new String[]{
                    "registerItem\\(\\s*\"([a-z0-9_]+)\"",
                    "registerBlockItem\\(\\s*\"([a-z0-9_]+)\"",
                    "registerBlockWithItem\\(\\s*\"([a-z0-9_]+)\"",
                    "BuiltInRegistries\\.ITEM,\\s*ChristmasSurvival\\.id\\(\"([a-z0-9_]+)\"\\)"
            }) {
                Matcher m = Pattern.compile(regex).matcher(src);
                while (m.find()) ids.add("christmassurvival:" + m.group(1));
            }
        }
        Path wearables = Path.of("src/main/java/com/christmassurvival/wearable/ModWearables.java");
        if (Files.exists(wearables)) {
            String src = Files.readString(wearables);
            Matcher m = Pattern.compile("(?:armor|trinket|dogWear|catWear|register)\\(\\s*\"([a-z0-9_]+)\"").matcher(src);
            while (m.find()) ids.add("christmassurvival:" + m.group(1));
        }
        return ids;
    }

    @Test
    void allWinterAndKarmaAdvancementsHaveValidParentsTriggersAndTranslations() throws IOException {
        Path advRoot = Path.of("src/main/resources/data/christmassurvival/advancement");
        JsonObject en = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/christmassurvival/lang/en_us.json"))).getAsJsonObject();
        JsonObject ru = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/christmassurvival/lang/ru_ru.json"))).getAsJsonObject();
        Set<String> registeredItems = loadRegisteredModItemIds();
        assertTrue(registeredItems.size() > 200, "Expected registered item scan to find mod items");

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
                    String iconId = display.getAsJsonObject("icon").get("id").getAsString();
                    if (iconId.startsWith("christmassurvival:")) {
                        assertTrue(registeredItems.contains(iconId), id + " references unregistered icon item: " + iconId);
                    }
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
                        if (crit.has("conditions") && crit.getAsJsonObject("conditions").has("items")) {
                            for (JsonElement itemPred : crit.getAsJsonObject("conditions").getAsJsonArray("items")) {
                                JsonObject predObj = itemPred.getAsJsonObject();
                                if (predObj.has("items")) {
                                    JsonElement itemsEl = predObj.get("items");
                                    if (itemsEl.isJsonPrimitive()) {
                                        String itemId = itemsEl.getAsString();
                                        if (itemId.startsWith("christmassurvival:")) {
                                            assertTrue(registeredItems.contains(itemId), id + " references unregistered trigger item: " + itemId);
                                        }
                                    } else if (itemsEl.isJsonArray()) {
                                        for (JsonElement el : itemsEl.getAsJsonArray()) {
                                            String itemId = el.getAsString();
                                            if (itemId.startsWith("christmassurvival:")) {
                                                assertTrue(registeredItems.contains(itemId), id + " references unregistered trigger item: " + itemId);
                                            }
                                        }
                                    }
                                }
                            }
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
