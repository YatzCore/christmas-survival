package com.christmassurvival.sculpt;

import com.christmassurvival.block.WinterSculptureBlock.Part;
import com.christmassurvival.sculpt.SculptingRecipes.Material;
import com.christmassurvival.sculpt.SculptingRecipes.Motif;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SculptureAssetsTest {
    private static JsonObject asset(String path) throws IOException {
        try (var stream = SculptureAssetsTest.class.getResourceAsStream("/assets/christmassurvival/" + path + ".json")) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void auroraPaletteAndBrushHaveLocalizedAssets() throws IOException {
        var textures = asset("models/item/aurora_brush").getAsJsonObject("textures");
        for (String layer : List.of("layer0", "layer1")) {
            String path = textures.get(layer).getAsString().split(":")[1];
            assertNotNull(getClass().getResource("/assets/christmassurvival/textures/" + path + ".png"));
        }
        assertNotNull(getClass().getResource("/data/christmassurvival/recipe/aurora_brush.json"));
        for (String locale : List.of("en_us", "ru_ru")) {
            var lang = asset("lang/" + locale);
            for (var pigment : Pigment.values()) {
                assertTrue(lang.has("paint.christmassurvival." + pigment.name().toLowerCase(java.util.Locale.ROOT)));
            }
            for (var brush : PaintBrush.values()) {
                String id = brush.name().toLowerCase(java.util.Locale.ROOT);
                assertTrue(lang.has("brush.christmassurvival." + id));
                assertTrue(lang.has("paint.christmassurvival.hint." + id));
            }
        }
    }

    @Test
    void catalogAndItemOverridesStayInSync() throws IOException {
        assertEquals(List.of("snowflake", "swan", "bear", "reindeer", "ded_moroz"),
                java.util.Arrays.stream(Motif.values()).limit(5).map(m -> m.id).toList());
        var en = asset("lang/en_us");
        var ru = asset("lang/ru_ru");
        assertEquals(en.keySet(), ru.keySet());
        var ids = new HashSet<String>();
        for (Material material : Material.values()) {
            String name = material == Material.ICE ? "ice_sculpture" : "snow_sculpture";
            var overrides = asset("models/item/" + name).getAsJsonArray("overrides");
            var recipes = SculptingRecipes.forMaterial(material);
            int i = 0;
            for (var recipe : recipes) {
                assertTrue(ids.add(recipe.id()));
                assertTrue(en.has(recipe.labelKey()), recipe.labelKey());
                if (recipe.lantern()) continue;
                var motif = Motif.values()[recipe.pattern() - (material == Material.ICE ? 1 : 0)];
                int base = SculptingRecipes.motifCost(motif);
                assertEquals(recipe.size().cost(base), recipe.cost());
                assertTrue(Size.SMALL.cost(base) < base && base < Size.LARGE.cost(base));
                var override = overrides.get(i++).getAsJsonObject();
                float predicate = (recipe.size().ordinal() * 16 + motif.modelIndex) / 64f;
                assertEquals(predicate, override.getAsJsonObject("predicate").get("christmassurvival:motif").getAsFloat());
                String path = override.get("model").getAsString().split(":")[1];
                assertTrue(path.contains(name + "_" + motif.id), path);
                asset("models/" + path);
            }
            assertEquals(Motif.values().length * 3, i);
            assertEquals(i, overrides.size());
        }
    }

    @Test
    void eachRotatedPartHasGeometryInsideItsOwnBlock() throws IOException {
        for (String name : List.of("ice_sculpture", "snow_sculpture")) {
            var states = asset("blockstates/" + name).getAsJsonObject("variants");
            for (var motif : Motif.values()) for (var part : Part.values()) {
                String suffix = ",motif=" + motif.id + ",size=" + part.getSerializedName();
                String path = null;
                int rotation = 0;
                for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                    var variant = states.getAsJsonObject("facing=" + facing.getSerializedName() + suffix);
                    assertNotNull(variant, suffix);
                    assertEquals(rotation, variant.get("y").getAsInt());
                    rotation += 90;
                    String model = variant.get("model").getAsString().split(":")[1];
                    if (path != null) assertEquals(path, model);
                    path = model;
                }
                var wrapper = asset("models/" + path);
                var model = asset("models/" + wrapper.get("parent").getAsString().split(":")[1]);
                var elements = model.getAsJsonArray("elements");
                assertFalse(elements.isEmpty(), path);
                for (var element : elements) {
                    var box = element.getAsJsonObject();
                    for (int axis = 0; axis < 3; axis++) {
                        float from = box.getAsJsonArray("from").get(axis).getAsFloat();
                        float to = box.getAsJsonArray("to").get(axis).getAsFloat();
                        assertTrue(0 <= from && from < to && to <= 16, path);
                    }
                }
            }
        }
    }
}
