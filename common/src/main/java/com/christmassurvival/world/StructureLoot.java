package com.christmassurvival.world;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The mod's things in chests around the world, each kind of place with its own: village houses keep sweets and
 * decorations, fishermen their tackle, smiths snow tools, igloos warm clothes, dungeons cursed coal and old
 * ornaments, treasure the rare stars. Added on top of the vanilla loot when a chest is first opened.
 */
public final class StructureLoot {
    private StructureLoot() {}

    record Entry(Supplier<? extends Item> item, int min, int max, int weight) {}

    /** A theme: the chance a chest gets anything, how many picks (1..maxRolls), and what can turn up. */
    record Theme(String id, float chance, int maxRolls, List<Entry> entries) {}

    private static Entry e(Supplier<? extends Item> item, int min, int max, int weight) {
        return new Entry(item, min, max, weight);
    }

    private static List<Theme> themes;

    /** Loot table paths (vanilla namespace) to the theme they get; the first prefix that matches wins. */
    private static final String[][] MATCH = {
            {"chests/village/village_fisher", "fisher"},
            {"chests/village/village_toolsmith", "smith"},
            {"chests/village/village_weaponsmith", "smith"},
            {"chests/village/village_armorer", "smith"},
            {"chests/village/village_snowy_house", "north_house"},
            {"chests/village/village_taiga_house", "north_house"},
            {"chests/village/", "house"},
            {"chests/igloo_chest", "igloo"},
            {"chests/shipwreck_supply", "ship"},
            {"chests/shipwreck_treasure", "treasure"},
            {"chests/buried_treasure", "treasure"},
            {"chests/end_city_treasure", "treasure"},
            {"chests/bastion", "treasure"},
            {"chests/pillager_outpost", "krampus"},
            {"chests/woodland_mansion", "krampus"},
            {"chests/simple_dungeon", "dungeon"},
            {"chests/abandoned_mineshaft", "dungeon"},
            {"chests/stronghold", "dungeon"},
            {"chests/ancient_city", "dungeon"},
            {"chests/ruined_portal", "dungeon"},
            {"chests/desert_pyramid", "south"},
            {"chests/jungle_temple", "south"},
            {"chests/trial_chambers", "dungeon"},
    };

    private static List<Theme> themes() {
        if (themes != null) return themes;
        List<Theme> t = new ArrayList<>();
        t.add(new Theme("house", 0.6f, 2, List.of(
                e(ModItems.CANDY_CANE, 1, 4, 10), e(ModItems.GINGERBREAD_MAN, 1, 3, 8), e(ModItems.SUGAR_COOKIE, 2, 5, 8),
                e(ModItems.CLEMENTINE, 1, 4, 6), e(ModItems.CHESTNUT, 2, 6, 6), e(ModItems.CHRISTMAS_BAUBLES, 1, 1, 4),
                e(ModItems.FESTIVE_BOWS, 1, 1, 4), e(ModItems.CHRISTMAS_TINSEL, 1, 1, 3), e(ModItems.CHRISTMAS_WREATH, 1, 1, 3),
                e(ModItems.CHRISTMAS_LIGHTS, 1, 2, 3), e(ModItems.RED_WRAPPING_PAPER, 1, 3, 3), e(ModItems.GREEN_WRAPPING_PAPER, 1, 3, 3),
                e(ModItems.CERAMIC_MUG, 1, 2, 3), e(ModItems.FESTIVE_SAPLING, 1, 1, 2), e(ModItems.SMALL_STAR, 1, 1, 1))));
        t.add(new Theme("north_house", 0.7f, 2, List.of(
                e(ModItems.PRYANIKI, 1, 4, 8), e(ModItems.PIROZHKI, 1, 3, 7), e(ModItems.DRIED_FRUIT, 2, 5, 7),
                e(ModItems.KASHA, 1, 1, 4), e(ModItems.CHESTNUT, 2, 6, 5), e(ModItems.CANDY_CANE, 1, 3, 5),
                e(ModItems.SOVIET_GLASS_ORNAMENTS, 1, 1, 3), e(ModItems.CHRISTMAS_LIGHTS, 1, 2, 3), e(ModItems.VENIK, 1, 1, 3),
                e(ModItems.CLAY_POT, 1, 2, 3), e(ModItems.CERAMIC_MUG, 1, 2, 3), e(ModItems.MORMYSHKA, 1, 2, 3),
                e(ModWearables.VALENKI, 1, 1, 1), e(ModWearables.USHANKA, 1, 1, 1), e(ModItems.RED_STAR, 1, 1, 1))));
        t.add(new Theme("fisher", 0.85f, 2, List.of(
                e(ModItems.MORMYSHKA, 1, 3, 10), e(ModItems.BLESNA, 1, 2, 7), e(ModItems.STUKALKA, 1, 1, 4),
                e(ModItems.ICE_FISHING_ROD, 1, 1, 3), e(ModItems.TIP_UP, 1, 2, 4), e(ModItems.ICE_AUGER, 1, 1, 2),
                e(ModItems.DRIED_WINTER_FISH, 1, 4, 6), e(ModItems.SMOKED_WINTER_FISH, 1, 3, 5), e(ModItems.FROST_SMELT, 1, 4, 5))));
        t.add(new Theme("smith", 0.6f, 1, List.of(
                e(ModItems.IRON_SNOW_SHOVEL, 1, 1, 6), e(ModItems.STONE_SNOW_SHOVEL, 1, 1, 6), e(ModItems.ICE_AUGER, 1, 1, 4),
                e(ModItems.BLESNA, 1, 2, 4), e(ModItems.STUKALKA, 1, 1, 3), e(ModItems.ICICLE_SWORD, 1, 1, 1))));
        t.add(new Theme("igloo", 1.0f, 3, List.of(
                e(ModWearables.MITTENS, 1, 1, 6), e(ModWearables.USHANKA, 1, 1, 4), e(ModWearables.VALENKI, 1, 1, 4),
                e(ModWearables.KNIT_SCARF, 1, 1, 5), e(ModWearables.THERMOMETER, 1, 1, 4), e(ModItems.HOT_COCOA, 1, 2, 6),
                e(ModItems.ICE_AUGER, 1, 1, 3), e(ModItems.MORMYSHKA, 1, 2, 4), e(ModItems.DRIED_WINTER_FISH, 2, 5, 6))));
        t.add(new Theme("ship", 0.5f, 1, List.of(
                e(ModItems.DRIED_WINTER_FISH, 2, 6, 8), e(ModItems.SMOKED_WINTER_FISH, 1, 4, 6), e(ModItems.CHESTNUT, 2, 6, 5),
                e(ModItems.CLEMENTINE, 1, 4, 5), e(ModItems.BLESNA, 1, 1, 2))));
        t.add(new Theme("treasure", 0.5f, 1, List.of(
                e(ModItems.GOLDEN_STAR, 1, 1, 6), e(ModItems.GRAND_STAR, 1, 1, 2), e(ModItems.RED_STAR, 1, 1, 3),
                e(ModItems.GOLD_WRAPPING_PAPER, 2, 4, 6), e(ModItems.SOVIET_GLASS_ORNAMENTS, 1, 1, 4),
                e(ModItems.BLACK_CAVIAR, 1, 2, 3), e(ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL, 1, 1, 1))));
        t.add(new Theme("krampus", 0.55f, 2, List.of(
                e(ModItems.CURSED_COAL, 1, 3, 10), e(ModItems.KRAMPUS_HORN, 1, 1, 2), e(ModWearables.KRAMPUS_FUR, 1, 2, 3),
                e(ModItems.FESTIVE_ORNAMENTS, 1, 1, 3), e(ModItems.RED_STAR, 1, 1, 2), e(ModItems.ROASTED_CHESTNUTS, 1, 3, 4))));
        t.add(new Theme("dungeon", 0.4f, 1, List.of(
                e(ModItems.CURSED_COAL, 1, 3, 8), e(ModItems.ICICLE, 2, 5, 6), e(ModItems.SOVIET_GLASS_ORNAMENTS, 1, 1, 3),
                e(ModItems.FESTIVE_ORNAMENTS, 1, 1, 3), e(ModItems.FROSTBLOOM_FERTILIZER, 1, 3, 4), e(ModItems.CANDY_CANE, 1, 3, 4),
                e(ModItems.GOLDEN_STAR, 1, 1, 1), e(ModItems.KRAMPUS_HORN, 1, 1, 1),
                e(ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL, 1, 1, 1))));
        t.add(new Theme("south", 0.45f, 1, List.of(
                e(ModItems.CLEMENTINE, 2, 6, 8), e(ModItems.DRIED_FRUIT, 2, 6, 8), e(ModItems.GOLD_WRAPPING_PAPER, 1, 3, 4),
                e(ModItems.GOLDEN_STAR, 1, 1, 2))));
        themes = t;
        return t;
    }

    /** The theme for a vanilla loot table, or null for tables that get none (they keep the old candy-cane treat). */
    static Theme themeFor(ResourceLocation table) {
        if (table == null || !"minecraft".equals(table.getNamespace())) return null;
        String path = table.getPath();
        for (String[] m : MATCH) {
            if (path.startsWith(m[0])) {
                for (Theme t : themes()) if (t.id().equals(m[1])) return t;
            }
        }
        return null;
    }

    /** The theme id a table path maps to (for tests). */
    static String themeIdFor(String path) {
        for (String[] m : MATCH) if (path.startsWith(m[0])) return m[1];
        return null;
    }

    /** Adds this table's themed finds to a freshly filled chest. True if the table has a theme. */
    public static boolean addTo(ResourceLocation table, Container container, long seed) {
        Theme theme = themeFor(table);
        if (theme == null) return false;
        RandomSource rand = RandomSource.create(seed ^ 0x6E8F1D2B9A41L);
        if (rand.nextFloat() >= theme.chance()) return true;
        int rolls = 1 + rand.nextInt(theme.maxRolls());
        int total = 0;
        for (Entry en : theme.entries()) total += en.weight();
        for (int r = 0; r < rolls; r++) {
            int pick = rand.nextInt(total);
            Entry chosen = theme.entries().get(0);
            for (Entry en : theme.entries()) {
                pick -= en.weight();
                if (pick < 0) { chosen = en; break; }
            }
            if (chosen.item() == null) continue;
            Item item;
            try {
                item = chosen.item().get();
            } catch (RuntimeException notRegistered) {
                continue;
            }
            int count = chosen.min() + (chosen.max() > chosen.min() ? rand.nextInt(chosen.max() - chosen.min() + 1) : 0);
            ItemStack stack = new ItemStack(item, Math.min(count, item.getDefaultMaxStackSize()));
            putInEmptySlot(container, stack, rand);
        }
        return true;
    }

    static void putInEmptySlot(Container container, ItemStack stack, RandomSource rand) {
        List<Integer> empty = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) if (container.getItem(i).isEmpty()) empty.add(i);
        if (!empty.isEmpty()) container.setItem(empty.get(rand.nextInt(empty.size())), stack);
    }
}
