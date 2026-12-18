package com.christmassurvival.almanac;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Patchouli-style 3-level encyclopedia registry for the Winter Almanac:
 * Chapter (8) -> Entry (30 dedicated topic guides) -> Spread (left & right 168px pages).
 * Pure data with zero client GL dependencies so JUnit validates all IDs, plates, and keys.
 */
public final class AlmanacContent {

    public sealed interface PageBlock permits Heading, Paragraph, TipCallout, ShadedPlate, MultiblockBlueprint, CraftingRecipe, PechRecipe, ItemGrid {}

    public record Heading(String textKey) implements PageBlock {}
    public record Paragraph(String textKey) implements PageBlock {}
    public record TipCallout(String textKey, int accentRgb) implements PageBlock {}
    public record ShadedPlate(String texturePath, String captionKey, String fxKind) implements PageBlock {}
    public record MultiblockBlueprint(String blueprintId, String captionKey) implements PageBlock {}
    public record CraftingRecipe(String titleKey, String resultItemId) implements PageBlock {}
    public record PechRecipe(String titleKey, String inputItemId, String resultItemId) implements PageBlock {}
    public record ItemGrid(String titleKey, List<String> itemIds) implements PageBlock {}

    public record Spread(List<PageBlock> left, List<PageBlock> right) {}
    public record Entry(String id, String iconItemId, String titleKey, String summaryKey, List<Spread> spreads) {}
    public record Chapter(String id, String iconItemId, int accentRgb, String titleKey, String subtitleKey, List<Entry> entries) {}

    public record Target(int chapterIndex, int entryIndex, int spreadIndex) {}

    private static final List<Chapter> CHAPTERS = buildChapters();
    private static final Map<String, Target> ITEM_LINKS = buildItemLinks(CHAPTERS);

    private AlmanacContent() {}

    public static List<Chapter> chapters() {
        return CHAPTERS;
    }

    public static Target findItemTarget(String fullItemId) {
        return ITEM_LINKS.get(fullItemId);
    }

    private static Map<String, Target> buildItemLinks(List<Chapter> chapters) {
        Map<String, Target> map = new HashMap<>();
        for (int ci = 0; ci < chapters.size(); ci++) {
            Chapter ch = chapters.get(ci);
            map.putIfAbsent(ch.iconItemId(), new Target(ci, 0, 0));
            for (int ei = 0; ei < ch.entries().size(); ei++) {
                Entry en = ch.entries().get(ei);
                map.putIfAbsent(en.iconItemId(), new Target(ci, ei, 0));
                for (int si = 0; si < en.spreads().size(); si++) {
                    Spread sp = en.spreads().get(si);
                    for (PageBlock b : sp.left()) indexBlock(map, b, ci, ei, si);
                    for (PageBlock b : sp.right()) indexBlock(map, b, ci, ei, si);
                }
            }
        }
        return Collections.unmodifiableMap(map);
    }

    private static void indexBlock(Map<String, Target> map, PageBlock b, int ci, int ei, int si) {
        if (b instanceof CraftingRecipe cr) {
            map.putIfAbsent(cr.resultItemId(), new Target(ci, ei, si));
        } else if (b instanceof PechRecipe pr) {
            map.putIfAbsent(pr.resultItemId(), new Target(ci, ei, si));
        } else if (b instanceof ItemGrid ig) {
            for (String id : ig.itemIds()) map.putIfAbsent(id, new Target(ci, ei, si));
        }
    }

    private static Entry entry(String id, String icon, List<Spread> spreads) {
        return new Entry(id, icon,
                "almanac.christmassurvival.en." + id + ".title",
                "almanac.christmassurvival.en." + id + ".sum",
                spreads);
    }

    private static List<Chapter> buildChapters() {
        return List.of(
                // 1. WEATHER & APPAREL
                new Chapter("weather", "christmassurvival:thermometer", 0xFF2B6E94,
                        "almanac.christmassurvival.ch.weather.title", "almanac.christmassurvival.ch.weather.sub",
                        List.of(
                                entry("weather_cycle", "christmassurvival:thermometer", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.weather_cycle.h1"),
                                                new Paragraph("almanac.christmassurvival.en.weather_cycle.p1"),
                                                new ShadedPlate("textures/gui/almanac/plate_weather.png",
                                                        "almanac.christmassurvival.en.weather_cycle.cap", "weather")),
                                        List.of(new Heading("almanac.christmassurvival.en.weather_cycle.h2"),
                                                new Paragraph("almanac.christmassurvival.en.weather_cycle.p2"),
                                                new TipCallout("almanac.christmassurvival.en.weather_cycle.tip", 0xFF1D5B8A))
                                ))),
                                entry("thermal_shovels", "christmassurvival:iron_snow_shovel", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.thermal_shovels.h1"),
                                                new Paragraph("almanac.christmassurvival.en.thermal_shovels.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.thermometer", "christmassurvival:thermometer")),
                                        List.of(new Heading("almanac.christmassurvival.en.thermal_shovels.h2"),
                                                new Paragraph("almanac.christmassurvival.en.thermal_shovels.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.shovels", List.of(
                                                        "christmassurvival:wooden_snow_shovel", "christmassurvival:stone_snow_shovel",
                                                        "christmassurvival:iron_snow_shovel", "christmassurvival:diamond_snow_shovel",
                                                        "christmassurvival:netherite_snow_shovel")))
                                ))),
                                entry("fur_wardrobe", "christmassurvival:shuba", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.fur_wardrobe.h1"),
                                                new Paragraph("almanac.christmassurvival.en.fur_wardrobe.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.valenki", "christmassurvival:valenki")),
                                        List.of(new Heading("almanac.christmassurvival.en.fur_wardrobe.h2"),
                                                new Paragraph("almanac.christmassurvival.en.fur_wardrobe.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.fur_gear", List.of(
                                                        "christmassurvival:ushanka", "christmassurvival:shuba",
                                                        "christmassurvival:valenki", "christmassurvival:knit_scarf",
                                                        "christmassurvival:mittens", "christmassurvival:cozy_slippers")))
                                ))),
                                entry("special_wear", "christmassurvival:anti_surveillance_beanie", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.special_wear.h1"),
                                                new Paragraph("almanac.christmassurvival.en.special_wear.p1"),
                                                new ItemGrid("almanac.christmassurvival.sh.special_wear", List.of(
                                                        "christmassurvival:snow_goggles", "christmassurvival:anti_surveillance_beanie",
                                                        "christmassurvival:fluffy_earmuffs", "christmassurvival:mistletoe_headband",
                                                        "christmassurvival:ugly_sweater", "christmassurvival:snowman_disguise"))),
                                        List.of(new Heading("almanac.christmassurvival.en.special_wear.h2"),
                                                new Paragraph("almanac.christmassurvival.en.special_wear.p2"),
                                                new TipCallout("almanac.christmassurvival.en.special_wear.tip", 0xFF7B1B1B))
                                )))
                        )),

                // 2. FIREWOOD, PECH & GREENHOUSES
                new Chapter("hearth", "christmassurvival:pech", 0xFF9E3B1E,
                        "almanac.christmassurvival.ch.hearth.title", "almanac.christmassurvival.ch.hearth.sub",
                        List.of(
                                entry("firewood_prep", "christmassurvival:chopping_block", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.firewood_prep.h1"),
                                                new Paragraph("almanac.christmassurvival.en.firewood_prep.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.chopping_block", "christmassurvival:chopping_block")),
                                        List.of(new Heading("almanac.christmassurvival.en.firewood_prep.h2"),
                                                new Paragraph("almanac.christmassurvival.en.firewood_prep.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.wood", List.of(
                                                        "christmassurvival:chopping_block", "christmassurvival:split_firewood",
                                                        "christmassurvival:seasoned_firewood", "christmassurvival:pech")))
                                ))),
                                entry("pech_stove", "christmassurvival:pech", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.pech_stove.h1"),
                                                new Paragraph("almanac.christmassurvival.en.pech_stove.p1"),
                                                new MultiblockBlueprint("pech_chimney", "almanac.christmassurvival.en.pech_stove.cap")),
                                        List.of(new Heading("almanac.christmassurvival.en.pech_stove.h2"),
                                                new Paragraph("almanac.christmassurvival.en.pech_stove.p2"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.pech", "christmassurvival:pech"))
                                ))),
                                entry("samovar_tea", "christmassurvival:samovar", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.samovar_tea.h1"),
                                                new Paragraph("almanac.christmassurvival.en.samovar_tea.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.samovar", "christmassurvival:samovar")),
                                        List.of(new Heading("almanac.christmassurvival.en.samovar_tea.h2"),
                                                new Paragraph("almanac.christmassurvival.en.samovar_tea.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.tea_drinks", List.of(
                                                        "christmassurvival:samovar", "christmassurvival:ceramic_mug",
                                                        "christmassurvival:samovar_tea", "christmassurvival:mulled_cider",
                                                        "christmassurvival:hot_cocoa", "christmassurvival:eggnog")))
                                ))),
                                entry("greenhouses", "christmassurvival:greenhouse_heater", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.greenhouses.h1"),
                                                new Paragraph("almanac.christmassurvival.en.greenhouses.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.greenhouse_heater", "christmassurvival:greenhouse_heater")),
                                        List.of(new Heading("almanac.christmassurvival.en.greenhouses.h2"),
                                                new Paragraph("almanac.christmassurvival.en.greenhouses.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.citrus", List.of(
                                                        "christmassurvival:greenhouse_heater", "christmassurvival:clementine_sapling",
                                                        "christmassurvival:clementine")))
                                )))
                        )),

                // 3. FEASTS, BAKERY & ICE CELLAR
                new Chapter("feast", "christmassurvival:borscht", 0xFF8C2D2D,
                        "almanac.christmassurvival.ch.feast.title", "almanac.christmassurvival.ch.feast.sub",
                        List.of(
                                entry("pech_soups", "christmassurvival:borscht", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.pech_soups.h1"),
                                                new Paragraph("almanac.christmassurvival.en.pech_soups.p1"),
                                                new PechRecipe("almanac.christmassurvival.rec.borscht", "christmassurvival:raw_borscht", "christmassurvival:borscht")),
                                        List.of(new Heading("almanac.christmassurvival.en.pech_soups.h2"),
                                                new Paragraph("almanac.christmassurvival.en.pech_soups.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.stew", List.of(
                                                        "christmassurvival:clay_pot", "christmassurvival:borscht",
                                                        "christmassurvival:kasha", "christmassurvival:ukha",
                                                        "christmassurvival:uzvar", "christmassurvival:bliny")))
                                ))),
                                entry("holiday_baking", "christmassurvival:karavai", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.holiday_baking.h1"),
                                                new Paragraph("almanac.christmassurvival.en.holiday_baking.p1"),
                                                new ItemGrid("almanac.christmassurvival.sh.breads", List.of(
                                                        "christmassurvival:karavai", "christmassurvival:kulich",
                                                        "christmassurvival:cozonac", "christmassurvival:banitsa",
                                                        "christmassurvival:pirozhki", "christmassurvival:pryaniki"))),
                                        List.of(new Heading("almanac.christmassurvival.en.holiday_baking.h2"),
                                                new Paragraph("almanac.christmassurvival.en.holiday_baking.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.holidays_food", List.of(
                                                        "christmassurvival:kutia", "christmassurvival:pitka",
                                                        "christmassurvival:herring_under_fur_coat", "christmassurvival:olivier_salad",
                                                        "christmassurvival:fruitcake")))
                                ))),
                                entry("ice_cellar_vault", "christmassurvival:ice_cellar_box", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.ice_cellar_vault.h1"),
                                                new Paragraph("almanac.christmassurvival.en.ice_cellar_vault.p1"),
                                                new MultiblockBlueprint("ice_cellar_vault", "almanac.christmassurvival.en.ice_cellar_vault.cap")),
                                        List.of(new Heading("almanac.christmassurvival.en.ice_cellar_vault.h2"),
                                                new Paragraph("almanac.christmassurvival.en.ice_cellar_vault.p2"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.ice_cellar_box", "christmassurvival:ice_cellar_box"),
                                                new ItemGrid("almanac.christmassurvival.sh.chilled", List.of(
                                                        "christmassurvival:stroganina", "christmassurvival:kholodets",
                                                        "christmassurvival:plombir")))
                                )))
                        )),

                // 4. BLACK BANYA & PRORUB
                new Chapter("banya", "christmassurvival:kamenka", 0xFF6E4B2E,
                        "almanac.christmassurvival.ch.banya.title", "almanac.christmassurvival.ch.banya.sub",
                        List.of(
                                entry("kamenka_banya", "christmassurvival:kamenka", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.kamenka_banya.h1"),
                                                new Paragraph("almanac.christmassurvival.en.kamenka_banya.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.kamenka", "christmassurvival:kamenka")),
                                        List.of(new Heading("almanac.christmassurvival.en.kamenka_banya.h2"),
                                                new Paragraph("almanac.christmassurvival.en.kamenka_banya.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.banya_gear", List.of(
                                                        "christmassurvival:kamenka", "christmassurvival:banya_bench",
                                                        "christmassurvival:banya_towel", "christmassurvival:ushat")))
                                ))),
                                entry("veniks_honey", "christmassurvival:venik", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.veniks_honey.h1"),
                                                new Paragraph("almanac.christmassurvival.en.veniks_honey.p1"),
                                                new ItemGrid("almanac.christmassurvival.sh.veniks", List.of(
                                                        "christmassurvival:venik", "christmassurvival:oak_venik",
                                                        "christmassurvival:nettle_venik"))),
                                        List.of(new Heading("almanac.christmassurvival.en.veniks_honey.h2"),
                                                new Paragraph("almanac.christmassurvival.en.veniks_honey.p2"),
                                                new TipCallout("almanac.christmassurvival.en.veniks_honey.tip", 0xFF9E5A1E))
                                ))),
                                entry("prorub_kreshchenie", "christmassurvival:ushat", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.prorub_kreshchenie.h1"),
                                                new Paragraph("almanac.christmassurvival.en.prorub_kreshchenie.p1"),
                                                new MultiblockBlueprint("cross_prorub", "almanac.christmassurvival.en.prorub_kreshchenie.cap")),
                                        List.of(new Heading("almanac.christmassurvival.en.prorub_kreshchenie.h2"),
                                                new Paragraph("almanac.christmassurvival.en.prorub_kreshchenie.p2"),
                                                new TipCallout("almanac.christmassurvival.en.prorub_kreshchenie.tip", 0xFF1D5B8A))
                                )))
                        )),

                // 5. ICE FISHING MASTERY
                new Chapter("fishing", "christmassurvival:ice_fishing_rod", 0xFF1E568E,
                        "almanac.christmassurvival.ch.fishing.title", "almanac.christmassurvival.ch.fishing.sub",
                        List.of(
                                entry("auger_tent", "christmassurvival:ice_auger", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.auger_tent.h1"),
                                                new Paragraph("almanac.christmassurvival.en.auger_tent.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.ice_auger", "christmassurvival:ice_auger")),
                                        List.of(new Heading("almanac.christmassurvival.en.auger_tent.h2"),
                                                new Paragraph("almanac.christmassurvival.en.auger_tent.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.fishing_kit", List.of(
                                                        "christmassurvival:ice_auger", "christmassurvival:ice_fishing_rod",
                                                        "christmassurvival:tip_up", "christmassurvival:ice_fishing_tent",
                                                        "christmassurvival:ice_stool")))
                                ))),
                                entry("depth_lures", "christmassurvival:sturgeon", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.depth_lures.h1"),
                                                new ShadedPlate("textures/gui/almanac/plate_fishing.png",
                                                        "almanac.christmassurvival.en.depth_lures.cap", "fishing"),
                                                new ItemGrid("almanac.christmassurvival.sh.lures", List.of(
                                                        "christmassurvival:mormyshka", "christmassurvival:blesna",
                                                        "christmassurvival:stukalka"))),
                                        List.of(new Heading("almanac.christmassurvival.en.depth_lures.h2"),
                                                new Paragraph("almanac.christmassurvival.en.depth_lures.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.fish_species", List.of(
                                                        "christmassurvival:perch", "christmassurvival:frost_smelt",
                                                        "christmassurvival:pike", "christmassurvival:burbot",
                                                        "christmassurvival:sturgeon", "christmassurvival:fish_trophy_plaque")))
                                )))
                        )),

                // 6. SPORTS, SKIS & SLEDS
                new Chapter("sports", "christmassurvival:santa_sleigh", 0xFFB3312C,
                        "almanac.christmassurvival.ch.sports.title", "almanac.christmassurvival.ch.sports.sub",
                        List.of(
                                entry("pond_hockey", "christmassurvival:hockey_stick", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.pond_hockey.h1"),
                                                new Paragraph("almanac.christmassurvival.en.pond_hockey.p1"),
                                                new ShadedPlate("textures/gui/almanac/plate_sports.png",
                                                        "almanac.christmassurvival.en.pond_hockey.cap", "sports")),
                                        List.of(new Heading("almanac.christmassurvival.en.pond_hockey.h2"),
                                                new Paragraph("almanac.christmassurvival.en.pond_hockey.p2"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.rink_scraper", "christmassurvival:rink_scraper"),
                                                new ItemGrid("almanac.christmassurvival.sh.hockey_items", List.of(
                                                        "christmassurvival:hockey_stick", "christmassurvival:hockey_puck",
                                                        "christmassurvival:hockey_goal", "christmassurvival:curling_stone_red",
                                                        "christmassurvival:curling_house", "christmassurvival:referee_whistle")))
                                ))),
                                entry("skis_gorka", "christmassurvival:wooden_skis", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.skis_gorka.h1"),
                                                new Paragraph("almanac.christmassurvival.en.skis_gorka.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.wooden_skis", "christmassurvival:wooden_skis")),
                                        List.of(new Heading("almanac.christmassurvival.en.skis_gorka.h2"),
                                                new Paragraph("almanac.christmassurvival.en.skis_gorka.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.skis_gorka", List.of(
                                                        "christmassurvival:wooden_skis", "christmassurvival:ski_poles",
                                                        "christmassurvival:ice_skates", "christmassurvival:snowshoes",
                                                        "christmassurvival:ledyanka")))
                                ))),
                                entry("sleds_flight", "christmassurvival:santa_sleigh", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.sleds_flight.h1"),
                                                new Paragraph("almanac.christmassurvival.en.sleds_flight.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.sled", "christmassurvival:sled")),
                                        List.of(new Heading("almanac.christmassurvival.en.sleds_flight.h2"),
                                                new Paragraph("almanac.christmassurvival.en.sleds_flight.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.sleds", List.of(
                                                        "christmassurvival:sled", "christmassurvival:sled_bells",
                                                        "christmassurvival:sleigh", "christmassurvival:troika_sleigh",
                                                        "christmassurvival:santa_sleigh")))
                                )))
                        )),

                // 7. SCULPTING, WILDLIFE, MAGIC & RITUALS
                new Chapter("traditions", "christmassurvival:brass_gramophone", 0xFF2D6A4F,
                        "almanac.christmassurvival.ch.traditions.title", "almanac.christmassurvival.ch.traditions.sub",
                        List.of(
                                entry("chisels_lanterns", "christmassurvival:ice_chisel", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.chisels_lanterns.h1"),
                                                new Paragraph("almanac.christmassurvival.en.chisels_lanterns.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.ice_lantern", "christmassurvival:ice_lantern")),
                                        List.of(new Heading("almanac.christmassurvival.en.chisels_lanterns.h2"),
                                                new Paragraph("almanac.christmassurvival.en.chisels_lanterns.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.craft_items", List.of(
                                                        "christmassurvival:snow_chisel", "christmassurvival:ice_chisel",
                                                        "christmassurvival:ice_lantern", "christmassurvival:carved_ice_lantern",
                                                        "christmassurvival:frostlight_shard")))
                                ))),
                                entry("winter_wildlife", "christmassurvival:bird_feeder", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.winter_wildlife.h1"),
                                                new Paragraph("almanac.christmassurvival.en.winter_wildlife.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.bird_feeder", "christmassurvival:bird_feeder")),
                                        List.of(new Heading("almanac.christmassurvival.en.winter_wildlife.h2"),
                                                new Paragraph("almanac.christmassurvival.en.winter_wildlife.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.wildlife", List.of(
                                                        "christmassurvival:bird_feeder", "christmassurvival:festive_feather",
                                                        "christmassurvival:shed_antler", "christmassurvival:wind_up_key",
                                                        "christmassurvival:nutcracker")))
                                ))),
                                entry("trees_music", "christmassurvival:brass_gramophone", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.trees_music.h1"),
                                                new Paragraph("almanac.christmassurvival.en.trees_music.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.brass_gramophone", "christmassurvival:brass_gramophone")),
                                        List.of(new Heading("almanac.christmassurvival.en.trees_music.h2"),
                                                new Paragraph("almanac.christmassurvival.en.trees_music.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.music_lights", List.of(
                                                        "christmassurvival:christmas_tree", "christmassurvival:garland_controller",
                                                        "christmassurvival:brass_gramophone", "christmassurvival:music_roll_midnight_chimes",
                                                        "christmassurvival:red_star", "christmassurvival:sparkler")))
                                ))),
                                entry("maslenitsa_rituals", "christmassurvival:maslenitsa_effigy", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.maslenitsa_rituals.h1"),
                                                new Paragraph("almanac.christmassurvival.en.maslenitsa_rituals.p1"),
                                                new MultiblockBlueprint("maslenitsa_pyre", "almanac.christmassurvival.en.maslenitsa_rituals.cap")),
                                        List.of(new Heading("almanac.christmassurvival.en.maslenitsa_rituals.h2"),
                                                new Paragraph("almanac.christmassurvival.en.maslenitsa_rituals.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.festivals", List.of(
                                                        "christmassurvival:maslenitsa_effigy", "christmassurvival:bliny",
                                                        "christmassurvival:christmas_cracker", "christmassurvival:paper_sky_lantern",
                                                        "christmassurvival:advent_calendar")))
                                )))
                        )),

                // 8. KARMA, FOLKLORE & BOSSES
                new Chapter("karma", "christmassurvival:santas_ledger", 0xFF6B1E66,
                        "almanac.christmassurvival.ch.karma.title", "almanac.christmassurvival.ch.karma.sub",
                        List.of(
                                entry("karma_ledger", "christmassurvival:santas_ledger", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.karma_ledger.h1"),
                                                new Paragraph("almanac.christmassurvival.en.karma_ledger.p1"),
                                                new ShadedPlate("textures/gui/almanac/plate_karma.png",
                                                        "almanac.christmassurvival.en.karma_ledger.cap", "karma")),
                                        List.of(new Heading("almanac.christmassurvival.en.karma_ledger.h2"),
                                                new Paragraph("almanac.christmassurvival.en.karma_ledger.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.mail", List.of(
                                                        "christmassurvival:santas_ledger", "christmassurvival:wishlist_letter",
                                                        "christmassurvival:festive_mailbox", "christmassurvival:paper_gift_box",
                                                        "christmassurvival:cursed_coal")))
                                ))),
                                entry("morozko_krampus", "christmassurvival:krampus_horn_crown", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.morozko_krampus.h1"),
                                                new Paragraph("almanac.christmassurvival.en.morozko_krampus.p1"),
                                                new ItemGrid("almanac.christmassurvival.sh.moroz_items", List.of(
                                                        "christmassurvival:posokh", "christmassurvival:rudolph_nose",
                                                        "christmassurvival:karma_badge"))),
                                        List.of(new Heading("almanac.christmassurvival.en.morozko_krampus.h2"),
                                                new Paragraph("almanac.christmassurvival.en.morozko_krampus.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.krampus_items", List.of(
                                                        "christmassurvival:krampus_horn", "christmassurvival:krampus_horn_crown",
                                                        "christmassurvival:krampus_bell", "christmassurvival:krampus_pelt_cloak")))
                                )))
                        )),

                // 9. DECORATIONS, PLAYER GEAR & PET OUTFITS
                new Chapter("decor_gear", "christmassurvival:christmas_baubles", 0xFF9B2C4A,
                        "almanac.christmassurvival.ch.decor_gear.title", "almanac.christmassurvival.ch.decor_gear.sub",
                        List.of(
                                entry("tree_decor", "christmassurvival:christmas_baubles", List.of(
                                        new Spread(
                                                List.of(new Heading("almanac.christmassurvival.en.tree_decor.h1"),
                                                        new Paragraph("almanac.christmassurvival.en.tree_decor.p1"),
                                                        new CraftingRecipe("almanac.christmassurvival.rec.christmas_garland", "christmassurvival:christmas_garland")),
                                                List.of(new Heading("almanac.christmassurvival.en.tree_decor.h2"),
                                                        new Paragraph("almanac.christmassurvival.en.tree_decor.p2"),
                                                        new ItemGrid("almanac.christmassurvival.sh.tree_decor", List.of(
                                                                "christmassurvival:christmas_baubles", "christmassurvival:christmas_garland",
                                                                "christmassurvival:christmas_lights", "christmassurvival:christmas_tinsel",
                                                                "christmassurvival:christmas_wreath", "christmassurvival:christmas_stocking",
                                                                "christmassurvival:festive_bows", "christmassurvival:festive_ornaments",
                                                                "christmassurvival:soviet_glass_ornaments", "christmassurvival:golden_star",
                                                                "christmassurvival:grand_star", "christmassurvival:small_star")))
                                        ),
                                        new Spread(
                                                List.of(new Heading("almanac.christmassurvival.en.tree_decor.h3"),
                                                        new Paragraph("almanac.christmassurvival.en.tree_decor.p3"),
                                                        new CraftingRecipe("almanac.christmassurvival.rec.aurora_brush", "christmassurvival:aurora_brush")),
                                                List.of(new Heading("almanac.christmassurvival.en.tree_decor.h4"),
                                                        new Paragraph("almanac.christmassurvival.en.tree_decor.p4"),
                                                        new ItemGrid("almanac.christmassurvival.sh.gifts_brush", List.of(
                                                                "christmassurvival:red_wrapping_paper", "christmassurvival:green_wrapping_paper",
                                                                "christmassurvival:blue_wrapping_paper", "christmassurvival:gold_wrapping_paper",
                                                                "christmassurvival:wooden_gift_box", "christmassurvival:reinforced_gift_box",
                                                                "christmassurvival:gift_box", "christmassurvival:aurora_brush")))
                                        )
                                )),
                                entry("player_gear", "christmassurvival:hand_warmer", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.player_gear.h1"),
                                                new Paragraph("almanac.christmassurvival.en.player_gear.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.hand_warmer", "christmassurvival:hand_warmer")),
                                        List.of(new Heading("almanac.christmassurvival.en.player_gear.h2"),
                                                new Paragraph("almanac.christmassurvival.en.player_gear.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.player_gear", List.of(
                                                        "christmassurvival:hand_warmer", "christmassurvival:snow_globe_pendant",
                                                        "christmassurvival:cursed_coal_gloves", "christmassurvival:santa_hat",
                                                        "christmassurvival:santa_coat", "christmassurvival:santa_trousers",
                                                        "christmassurvival:santa_boots", "christmassurvival:santas_sack",
                                                        "christmassurvival:paper_party_crown")))
                                ))),
                                entry("hockey_stencils", "christmassurvival:hockey_helmet_red", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.hockey_stencils.h1"),
                                                new Paragraph("almanac.christmassurvival.en.hockey_stencils.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.hockey_jersey_red", "christmassurvival:hockey_jersey_red")),
                                        List.of(new Heading("almanac.christmassurvival.en.hockey_stencils.h2"),
                                                new Paragraph("almanac.christmassurvival.en.hockey_stencils.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.hockey_stencils", List.of(
                                                        "christmassurvival:hockey_helmet_red", "christmassurvival:hockey_jersey_red",
                                                        "christmassurvival:hockey_pads_red", "christmassurvival:hockey_gloves_red",
                                                        "christmassurvival:hockey_helmet_blue", "christmassurvival:hockey_jersey_blue",
                                                        "christmassurvival:hockey_pads_blue", "christmassurvival:hockey_gloves_blue",
                                                        "christmassurvival:team_flag_red", "christmassurvival:team_flag_blue",
                                                        "christmassurvival:sweater_stencil_snowflake", "christmassurvival:sweater_stencil_reindeer",
                                                        "christmassurvival:sweater_stencil_christmas_tree", "christmassurvival:sweater_stencil_krampus",
                                                        "christmassurvival:sweater_stencil_evil_snowman", "christmassurvival:sweater_stencil_creeper")))
                                ))),
                                entry("pet_companions", "christmassurvival:dog_santa_costume", List.of(new Spread(
                                        List.of(new Heading("almanac.christmassurvival.en.pet_companions.h1"),
                                                new Paragraph("almanac.christmassurvival.en.pet_companions.p1"),
                                                new CraftingRecipe("almanac.christmassurvival.rec.warm_pet_treat", "christmassurvival:warm_pet_treat")),
                                        List.of(new Heading("almanac.christmassurvival.en.pet_companions.h2"),
                                                new Paragraph("almanac.christmassurvival.en.pet_companions.p2"),
                                                new ItemGrid("almanac.christmassurvival.sh.pet_gear", List.of(
                                                        "christmassurvival:dog_husky_vest", "christmassurvival:dog_reindeer_costume",
                                                        "christmassurvival:dog_santa_costume", "christmassurvival:dog_winter_parka",
                                                        "christmassurvival:cat_elf_costume", "christmassurvival:cat_knit_sweater",
                                                        "christmassurvival:cat_krampus_costume", "christmassurvival:cat_snowman_costume",
                                                        "christmassurvival:warm_pet_treat", "christmassurvival:reindeer_tack",
                                                        "christmassurvival:reindeer_antlers", "christmassurvival:harness_bells")))
                                )))
                        ))
        );
    }
}
