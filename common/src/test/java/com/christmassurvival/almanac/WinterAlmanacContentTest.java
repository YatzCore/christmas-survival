package com.christmassurvival.almanac;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WinterAlmanacContentTest {

    @Test
    void allChaptersEntriesPlatesBlueprintsRecipesAndTranslationsExistInEnAndRu() throws IOException {
        JsonObject en = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/christmassurvival/lang/en_us.json"))).getAsJsonObject();
        JsonObject ru = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/christmassurvival/lang/ru_ru.json"))).getAsJsonObject();
        Path assetsRoot = Path.of("src/main/resources/assets/christmassurvival");

        assertTrue(Files.exists(assetsRoot.resolve("textures/gui/almanac_book.png")), "Missing main almanac book GUI texture");
        assertTrue(Files.exists(assetsRoot.resolve("textures/gui/almanac_widgets.png")), "Missing almanac widgets sprite sheet");
        assertTrue(Files.exists(assetsRoot.resolve("textures/item/winter_almanac.png")), "Missing winter_almanac item texture");
        assertTrue(Files.exists(Path.of("src/main/resources/data/christmassurvival/recipe/winter_almanac.json")), "Missing winter_almanac recipe");

        List<AlmanacContent.Chapter> chapters = AlmanacContent.chapters();
        assertEquals(9, chapters.size(), "Expected all 9 Almanac chapters");

        int totalEntries = 0;
        Set<String> blueprints = new HashSet<>();
        Set<String> plates = new HashSet<>();
        int craftingRecipes = 0;

        for (AlmanacContent.Chapter ch : chapters) {
            assertKey(en, ru, ch.titleKey());
            assertKey(en, ru, ch.subtitleKey());
            assertNotNull(AlmanacContent.findItemTarget(ch.iconItemId()), "Unlinked chapter icon: " + ch.iconItemId());
            assertFalse(ch.entries().isEmpty(), "Empty chapter: " + ch.id());

            for (AlmanacContent.Entry enItem : ch.entries()) {
                totalEntries++;
                assertKey(en, ru, enItem.titleKey());
                assertKey(en, ru, enItem.summaryKey());
                assertNotNull(AlmanacContent.findItemTarget(enItem.iconItemId()), "Unlinked entry icon: " + enItem.iconItemId());
                assertFalse(enItem.spreads().isEmpty(), "Empty entry: " + enItem.id());

                for (AlmanacContent.Spread sp : enItem.spreads()) {
                    craftingRecipes += checkBlocks(sp.left(), en, ru, assetsRoot, blueprints, plates);
                    craftingRecipes += checkBlocks(sp.right(), en, ru, assetsRoot, blueprints, plates);
                }
            }
        }

        assertEquals(29, totalEntries, "Expected all 29 Almanac topic entries");
        assertEquals(Set.of("pech_chimney", "ice_cellar_vault", "cross_prorub", "maslenitsa_pyre"), blueprints);
        assertEquals(4, plates.size(), "Expected 4 shaded pixel-art plates");
        assertTrue(craftingRecipes >= 12, "Expected at least 12 live 3x3 crafting recipes in the Almanac");

        // Verify screen chrome keys & zero awkward clipped Russian tokens
        for (String key : List.of(
                "screen.christmassurvival.almanac.title",
                "screen.christmassurvival.almanac.search",
                "screen.christmassurvival.almanac.intro",
                "screen.christmassurvival.almanac.weather_now",
                "screen.christmassurvival.almanac.weather_hint_storm",
                "screen.christmassurvival.almanac.weather_hint_calm",
                "screen.christmassurvival.almanac.chapters_heading",
                "screen.christmassurvival.almanac.entries_heading",
                "screen.christmassurvival.almanac.pick_entry",
                "screen.christmassurvival.almanac.chapter_index_tip",
                "screen.christmassurvival.almanac.search_results",
                "screen.christmassurvival.almanac.no_results",
                "screen.christmassurvival.almanac.back",
                "screen.christmassurvival.almanac.home",
                "screen.christmassurvival.almanac.prev_page",
                "screen.christmassurvival.almanac.next_page",
                "screen.christmassurvival.almanac.layer_all"
        )) {
            assertKey(en, ru, key);
        }
    }

    private static int checkBlocks(
            List<AlmanacContent.PageBlock> blocks,
            JsonObject en,
            JsonObject ru,
            Path assetsRoot,
            Set<String> blueprints,
            Set<String> plates
    ) {
        int craftCount = 0;
        for (AlmanacContent.PageBlock b : blocks) {
            switch (b) {
                case AlmanacContent.Heading h -> assertKey(en, ru, h.textKey());
                case AlmanacContent.Paragraph p -> assertKey(en, ru, p.textKey());
                case AlmanacContent.TipCallout t -> assertKey(en, ru, t.textKey());
                case AlmanacContent.ShadedPlate sp -> {
                    assertKey(en, ru, sp.captionKey());
                    assertTrue(Files.exists(assetsRoot.resolve(sp.texturePath())), "Missing shaded plate: " + sp.texturePath());
                    plates.add(sp.texturePath());
                }
                case AlmanacContent.MultiblockBlueprint mb -> {
                    assertKey(en, ru, mb.captionKey());
                    assertFalse(mb.blueprintId().isBlank());
                    blueprints.add(mb.blueprintId());
                }
                case AlmanacContent.CraftingRecipe cr -> {
                    assertKey(en, ru, cr.titleKey());
                    assertItemModelExists(assetsRoot, cr.resultItemId());
                    assertNotNull(AlmanacContent.findItemTarget(cr.resultItemId()));
                    craftCount++;
                }
                case AlmanacContent.PechRecipe pr -> {
                    assertKey(en, ru, pr.titleKey());
                    assertItemModelExists(assetsRoot, pr.inputItemId());
                    assertItemModelExists(assetsRoot, pr.resultItemId());
                    assertNotNull(AlmanacContent.findItemTarget(pr.resultItemId()));
                }
                case AlmanacContent.ItemGrid ig -> {
                    assertKey(en, ru, ig.titleKey());
                    assertFalse(ig.itemIds().isEmpty());
                    for (String id : ig.itemIds()) {
                        assertItemModelExists(assetsRoot, id);
                    }
                }
            }
        }
        return craftCount;
    }

    private static void assertItemModelExists(Path assetsRoot, String fullItemId) {
        if (fullItemId.startsWith("christmassurvival:")) {
            String name = fullItemId.substring("christmassurvival:".length());
            assertTrue(Files.exists(assetsRoot.resolve("models/item/" + name + ".json")),
                    "Almanac references missing item model (would render empty slot): " + fullItemId);
        }
    }

    private static void assertKey(JsonObject en, JsonObject ru, String key) {
        assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "Missing EN key: " + key);
        assertTrue(ru.has(key) && !ru.get(key).getAsString().isBlank(), "Missing RU key: " + key);
        String ruVal = ru.get(key).getAsString();
        assertFalse(ruVal.contains("r="), "Raw code token in RU translation for " + key + ": " + ruVal);
        assertFalse(ruVal.contains("Оглавл."), "Clipped Russian abbreviation in " + key + ": " + ruVal);
    }
}
