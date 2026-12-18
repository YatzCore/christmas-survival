package com.christmassurvival.fishing;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IceRodModelTest {
    @Test
    void rodIsSolidAndFitsMinecraftModelBounds() throws Exception {
        String root = "/assets/christmassurvival/";
        try (var stream = getClass().getResourceAsStream(root + "models/item/ice_fishing_rod.json")) {
            assertNotNull(stream);
            var model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            var elements = model.getAsJsonArray("elements");
            assertTrue(elements.size() > 20);
            int blank = 0, spool = 0;
            for (var element : elements) {
                var box = element.getAsJsonObject();
                for (int axis=0; axis<3; axis++) {
                    double start = box.getAsJsonArray("from").get(axis).getAsDouble();
                    double end = box.getAsJsonArray("to").get(axis).getAsDouble();
                    assertTrue(start >= -16 && start < end && end <= 32);
                }
                assertEquals(6,box.getAsJsonObject("faces").size());
                var face = box.getAsJsonObject("faces").getAsJsonObject("up");
                if (face.has("tintindex")) {
                    if (face.get("tintindex").getAsInt() == 1) spool++;
                    if (face.get("tintindex").getAsInt() == 2) blank++;
                }
            }
            assertTrue(spool > 10 && blank > 30, "Missing moving reel or segmented shaft");
            for (var view : List.of("gui","ground","fixed","firstperson_lefthand","firstperson_righthand",
                    "thirdperson_lefthand","thirdperson_righthand")) assertTrue(model.getAsJsonObject("display").has(view));
            assertNotNull(getClass().getResource(root + "textures/block/ice_fishing_gear.png"));
        }
    }
}
