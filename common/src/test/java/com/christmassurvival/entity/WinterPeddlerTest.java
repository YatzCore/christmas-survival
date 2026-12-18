package com.christmassurvival.entity;

import com.christmassurvival.client.entity.VillagerWinterWardrobeLayer;
import com.christmassurvival.world.PeddlerCottageBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WinterPeddlerTest {

    @Test
    void allPeddlerTradeItemsHaveValidModelsAndDistinctBaskets() {
        assertEquals(5, WinterPeddlerTrades.ALL_BASKETS.size(), "Expected 5 themed mod trade baskets");
        Path modelsRoot = Path.of("src/main/resources/assets/christmassurvival/models/item");
        List<String> items = WinterPeddlerTrades.allItemPaths();
        assertTrue(items.size() >= 45, "Expected broad rotating mod catalog, got " + items.size());

        Set<String> unique = new HashSet<>();
        for (String id : items) {
            assertTrue(unique.add(id), "Duplicate trade item across baskets: " + id);
            assertTrue(Files.exists(modelsRoot.resolve(id + ".json")),
                    "Peddler trade references missing item model: " + id);
        }
    }

    @Test
    void villagerWardrobeSelectionIsDeterministicAndUsesAllPalettes() {
        Set<Integer> seenColors = new HashSet<>();
        boolean seenUshanka = false;
        boolean seenBeanie = false;
        for (int i = 0; i < 60; i++) {
            UUID id = new UUID(i * 7919L, i * 104729L);
            int c1 = VillagerWinterWardrobeLayer.paletteFor(id);
            int c2 = VillagerWinterWardrobeLayer.paletteFor(id);
            assertEquals(c1, c2);
            seenColors.add(c1);
            if (VillagerWinterWardrobeLayer.wearsUshanka(id)) seenUshanka = true;
            else seenBeanie = true;
        }
        assertEquals(VillagerWinterWardrobeLayer.PALETTES.length, seenColors.size());
        assertTrue(seenUshanka && seenBeanie);
    }

    @Test
    void peddlerCottageVillageSelectionIsRoughlyFortyPercentAndOrientationPreservesDistance() {
        int hits = 0;
        for (int i = 0; i < 200; i++) {
            BoundingBox box = new BoundingBox(i * 128, 60, -i * 96, i * 128 + 64, 90, -i * 96 + 64);
            if (PeddlerCottageBuilder.shouldVillageHaveCottage(123456789L, box)) hits++;
        }
        assertTrue(hits >= 50 && hits <= 115, "Expected ~40% cottage rate across 200 villages, got " + hits);

        BlockPos origin = new BlockPos(100, 64, 200);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos front = PeddlerCottageBuilder.localToWorld(origin, dir, 0, 1, 2);
            assertEquals(origin.relative(dir, 2).above(), front);
        }
    }

    @Test
    void peddlerAssetsAndTranslationsExistInEnAndRu() throws IOException {
        Path assets = Path.of("src/main/resources/assets/christmassurvival");
        assertTrue(Files.exists(assets.resolve("textures/entity/winter_peddler.png")));
        assertTrue(Files.exists(assets.resolve("textures/entity/villager_winter_wardrobe.png")));
        assertTrue(Files.exists(assets.resolve("models/item/winter_peddler_spawn_egg.json")));

        JsonObject en = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
        JsonObject ru = JsonParser.parseString(Files.readString(assets.resolve("lang/ru_ru.json"))).getAsJsonObject();
        for (String key : List.of(
                "entity.christmassurvival.winter_peddler",
                "item.christmassurvival.winter_peddler_spawn_egg",
                "message.christmassurvival.peddler_arrived",
                "command.christmassurvival.peddler.spawned",
                "command.christmassurvival.peddler.cottage_built",
                "config.christmassurvival.option.villagerWinterWardrobe",
                "config.christmassurvival.option.villagerWinterWardrobe.tooltip",
                "config.christmassurvival.option.winterPeddlerEnabled",
                "config.christmassurvival.option.winterPeddlerEnabled.tooltip"
        )) {
            assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "Missing EN key: " + key);
            assertTrue(ru.has(key) && !ru.get(key).getAsString().isBlank(), "Missing RU key: " + key);
        }
    }
}
