package com.christmassurvival.worldgen.structure;

import com.christmassurvival.registry.ModStructures;
import com.christmassurvival.wearable.ModWearables;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LandmarkDataTest {
    private static final Path DATA = Path.of("src/main/resources/data/christmassurvival");
    private static final String MOD = "christmassurvival:";

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static JsonObject read(String directory, String id) throws IOException {
        return JsonParser.parseString(Files.readString(DATA.resolve(directory).resolve(id + ".json"))).getAsJsonObject();
    }

    @Test
    void allFourStartsReferenceTheirOwnBiomeTagsAndDistinctValidPlacements() throws Exception {
        Set<String> biomes = new HashSet<>();
        for (var field : Biomes.class.getFields()) {
            if (field.get(null) instanceof ResourceKey<?> key) biomes.add(key.location().toString());
        }
        Set<Integer> salts = new HashSet<>();
        for (Landmark landmark : Landmark.values()) {
            String id = landmark.getSerializedName();
            var start = read("worldgen/structure", id);
            assertEquals(MOD + ModStructures.ID, start.get("type").getAsString());
            assertEquals(id, start.get("landmark").getAsString());
            assertEquals("surface_structures", start.get("step").getAsString());
            assertTrue(start.get("spawn_overrides").isJsonObject());
            assertEquals("#" + MOD + "has_structure/" + id, start.get("biomes").getAsString());
            var values = read("tags/worldgen/biome/has_structure", id).getAsJsonArray("values");
            assertFalse(values.isEmpty());
            values.forEach(b -> assertTrue(biomes.contains(b.getAsString()), b.toString()));

            var set = read("worldgen/structure_set", id);
            var selections = set.getAsJsonArray("structures");
            assertEquals(1, selections.size());
            assertEquals(MOD + id, selections.get(0).getAsJsonObject().get("structure").getAsString());
            assertEquals(1, selections.get(0).getAsJsonObject().get("weight").getAsInt());
            var placement = assertInstanceOf(RandomSpreadStructurePlacement.class,
                    StructurePlacement.CODEC.parse(JsonOps.INSTANCE, set.get("placement")).getOrThrow());
            assertTrue(placement.spacing() > placement.separation());
            assertTrue(salts.add(set.getAsJsonObject("placement").get("salt").getAsInt()));
        }
        assertEquals(4, salts.size());
    }

    @Test
    void landmarkBlocksAreAvailableOnBothLoaders() throws IOException {
        String fabric = loaderSource("fabric", "Fabric");
        String neo = loaderSource("neoforge", "NeoForge");
        for (String name : Set.of("christmas_tree", "christmas_tree_part", "iron_gift_box", "wall_christmas_lights",
                "wall_soviet_glass_ornaments", "icicle", "samovar", "pech", "kamenka", "banya_bench", "ushat",
                "banya_door", "chimney", "thermometer", "placed_clay_pot", "ice_hole", "ice_stool", "ice_tent",
                "ice_tent_part", "lake_ice")) {
            assertTrue(fabric.contains("BuiltInRegistries.BLOCK, ChristmasSurvival.id(\"" + name + "\")"), name);
            assertTrue(neo.contains("BLOCKS.register(\"" + name + "\""), name);
        }
    }

    @Test
    void chestsUseRegisteredItemsAndValidLootPools() throws IOException {
        // Common tests have vanilla registries only. Check mod names against both loaders and their shared wearables.
        String fabric = loaderSource("fabric", "Fabric");
        String neo = loaderSource("neoforge", "NeoForge");
        for (Landmark landmark : Landmark.values()) {
            var table = read("loot_table/chests/structures", landmark.getSerializedName());
            assertEquals("minecraft:chest", table.get("type").getAsString());
            Set<String> contents = new HashSet<>();
            for (var pool : table.getAsJsonArray("pools")) {
                assertEquals(1, pool.getAsJsonObject().get("rolls").getAsInt());
                for (var entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                    JsonObject item = entry.getAsJsonObject();
                    assertEquals("minecraft:item", item.get("type").getAsString());
                    ResourceLocation id = ResourceLocation.parse(item.get("name").getAsString());
                    contents.add(id.getPath());
                    if (id.getNamespace().equals("minecraft")) {
                        assertTrue(BuiltInRegistries.ITEM.containsKey(id), id.toString());
                    } else {
                        assertEquals("christmassurvival", id.getNamespace());
                        String name = id.getPath();
                        if (ModWearables.ALL.stream().noneMatch(ref -> ref.id().equals(name))) {
                            assertTrue(fabric.contains("BuiltInRegistries.ITEM, ChristmasSurvival.id(\"" + name + "\")"), name);
                            assertTrue(neo.contains("ITEMS.register(\"" + name + "\""), name);
                        }
                        // Validate the rest of the JSON with the game's codec using a known vanilla item.
                        item.addProperty("name", "minecraft:stick");
                    }
                }
            }
            LootTable.DIRECT_CODEC.parse(JsonOps.INSTANCE, table).getOrThrow();
            assertEquals(switch (landmark) {
                case TAIGA_IZBA -> Set.of("spruce_log", "clay_pot", "dried_winter_fish", "venik", "oak_venik",
                        "ushanka", "valenki", "mittens");
                case ICE_FISHING_CAMP -> Set.of("mormyshka", "blesna", "stukalka", "ice_auger", "tip_up", "dried_winter_fish");
                case FROST_TEREM -> Set.of("red_star", "frostbloom_fertilizer", "black_caviar", "soviet_glass_ornaments", "pryaniki");
                case KRAMPUS_SMOKEHOUSE -> Set.of("cursed_coal", "krampus_fur", "krampus_horn");
            }, contents);
        }
    }

    private static String loaderSource(String module, String suffix) throws IOException {
        return Files.readString(Path.of("..", module, "src/main/java/com/christmassurvival", module,
                "ChristmasSurvival" + suffix + ".java"));
    }
}
