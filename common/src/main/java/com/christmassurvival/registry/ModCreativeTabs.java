package com.christmassurvival.registry;

import com.christmassurvival.platform.Services;
import com.christmassurvival.sculpt.SculptingRecipes;
import com.christmassurvival.vehicle.ModVehicles;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared definitions for all 6 sorted Christmas Survival creative inventory tabs across Fabric and NeoForge.
 */
public final class ModCreativeTabs {
    public record TabDef(String id, Supplier<? extends Item> icon, Consumer<CreativeModeTab.Output> populator) {}

    public static final TabDef DECOR = new TabDef(
            "decor",
            () -> ModItems.CHRISTMAS_TREE.get(),
            output -> {
                // Trees & snow architecture
                output.accept(ModItems.FESTIVE_SAPLING.get());
                output.accept(ModItems.FROSTBLOOM_FERTILIZER.get());
                output.accept(ModItems.CHRISTMAS_TREE.get());
                output.accept(ModItems.CHRISTMAS_STOCKING.get());
                output.accept(ModItems.CHRISTMAS_WREATH.get());
                output.accept(ModItems.ICICLE.get());
                output.accept(ModItems.GORKA_ICE.get());
                output.accept(ModItems.GORKA_ICE_SLAB.get());
                output.accept(ModItems.GORKA_ICE_STAIRS.get());
                // Ornaments, stars, strands & lights
                output.accept(ModItems.CHRISTMAS_BAUBLES.get());
                output.accept(ModItems.FESTIVE_ORNAMENTS.get());
                output.accept(ModItems.SOVIET_GLASS_ORNAMENTS.get());
                output.accept(ModItems.SMALL_STAR.get());
                output.accept(ModItems.GOLDEN_STAR.get());
                output.accept(ModItems.GRAND_STAR.get());
                output.accept(ModItems.RED_STAR.get());
                output.accept(ModItems.CHRISTMAS_TINSEL.get());
                output.accept(ModItems.CHRISTMAS_GARLAND.get());
                output.accept(ModItems.CHRISTMAS_LIGHTS.get());
                output.accept(ModItems.FESTIVE_BOWS.get());
                output.accept(ModItems.GARLAND_CONTROLLER.get());
                output.accept(ModItems.BIRD_FEEDER.get());
                output.accept(ModItems.ICE_LANTERN.get());
                output.accept(ModItems.CARVED_ICE_LANTERN.get());
                for (var entry : SculptingRecipes.ALL) {
                    if (!entry.lantern()) output.accept(entry.result().get());
                }
                output.accept(ModItems.CHOPPING_BLOCK.get());
                output.accept(ModItems.SPLIT_FIREWOOD.get());
                output.accept(ModItems.SEASONED_FIREWOOD.get());
                output.accept(ModItems.CLEMENTINE_SAPLING.get());
                output.accept(ModItems.CLEMENTINE_LEAVES.get());
                output.accept(ModItems.GREENHOUSE_HEATER.get());
                output.accept(ModItems.ICE_CELLAR_BOX.get());
                output.accept(ModItems.BRASS_GRAMOPHONE.get());
                output.accept(ModItems.FESTIVE_MAILBOX.get());
                output.accept(ModItems.ADVENT_CALENDAR.get());
                output.accept(ModItems.MASLENITSA_EFFIGY.get());
            }
    );

    public static final TabDef FOOD = new TabDef(
            "food",
            () -> ModItems.SAMOVAR.get(),
            output -> {
                // Stoves & vessels
                output.accept(ModItems.PECH.get());
                output.accept(ModItems.CHIMNEY.get());
                output.accept(ModItems.SAMOVAR.get());
                output.accept(ModItems.CLAY_POT.get());
                output.accept(ModItems.UNFIRED_CLAY_MUG.get());
                output.accept(ModItems.CERAMIC_MUG.get());
                output.accept(ModItems.MILK_AND_COOKIES_PLATE.get());
                // Warm drinks
                output.accept(ModItems.SAMOVAR_TEA.get());
                output.accept(ModItems.HOT_COCOA.get());
                output.accept(ModItems.MARSHMALLOW.get());
                output.accept(ModItems.MARSHMALLOW_COCOA.get());
                output.accept(ModItems.MULLED_CIDER.get());
                output.accept(ModItems.PEPPERMINT_TEA.get());
                output.accept(ModItems.EGGNOG.get());
                output.accept(ModItems.RAW_UZVAR.get());
                output.accept(ModItems.UZVAR.get());
                // Treats & snacks
                output.accept(ModItems.CANDY_CANE.get());
                output.accept(ModItems.SUGAR_COOKIE.get());
                output.accept(ModItems.GINGERBREAD_MAN.get());
                output.accept(ModItems.CLEMENTINE.get());
                output.accept(ModItems.RAW_KHOLODETS.get());
                output.accept(ModItems.KHOLODETS.get());
                output.accept(ModItems.PLOMBIR_MIX.get());
                output.accept(ModItems.PLOMBIR.get());
                output.accept(ModItems.CHESTNUT.get());
                output.accept(ModItems.ROASTED_CHESTNUTS.get());
                output.accept(ModItems.FRUITCAKE.get());
                output.accept(ModItems.DRIED_FRUIT.get());
                output.accept(ModItems.WARM_PET_TREAT.get());
                // Holiday dishes & baked goods
                output.accept(ModItems.PITKA.get());
                output.accept(ModItems.OLIVIER_SALAD.get());
                output.accept(ModItems.HERRING_UNDER_FUR_COAT.get());
                output.accept(ModItems.KUTIA.get());
                output.accept(ModItems.PRYANIKI.get());
                output.accept(ModItems.COZONAC.get());
                output.accept(ModItems.BANITSA.get());
                output.accept(ModItems.RAW_BORSCHT.get());
                output.accept(ModItems.BORSCHT.get());
                output.accept(ModItems.RAW_KASHA.get());
                output.accept(ModItems.KASHA.get());
                output.accept(ModItems.RAW_PIROZHKI.get());
                output.accept(ModItems.PIROZHKI.get());
                output.accept(ModItems.KARAVAI_DOUGH.get());
                output.accept(ModItems.KARAVAI.get());
                output.accept(ModItems.BLINY_BATTER.get());
                output.accept(ModItems.BLINY.get());
                output.accept(ModItems.KULICH_DOUGH.get());
                output.accept(ModItems.KULICH.get());
            }
    );

    public static final TabDef FISHING = new TabDef(
            "fishing",
            () -> ModItems.ICE_FISHING_ROD.get(),
            output -> {
                // Gear, lures & ice shelter
                output.accept(ModItems.ICE_AUGER.get());
                output.accept(ModItems.ICE_FISHING_ROD.get());
                output.accept(ModItems.TIP_UP.get());
                output.accept(ModItems.MORMYSHKA.get());
                output.accept(ModItems.BLESNA.get());
                output.accept(ModItems.STUKALKA.get());
                output.accept(ModItems.ICE_STOOL.get());
                output.accept(ModItems.ICE_FISHING_TENT.get());
                output.accept(ModItems.FISH_TROPHY_PLAQUE.get());
                // Fresh catch
                output.accept(ModItems.PERCH.get());
                output.accept(ModItems.FROST_SMELT.get());
                output.accept(ModItems.PIKE.get());
                output.accept(ModItems.BURBOT.get());
                output.accept(ModItems.STURGEON.get());
                // Smoked, cured & fish cuisine
                output.accept(ModItems.SMOKED_WINTER_FISH.get());
                output.accept(ModItems.DRIED_WINTER_FISH.get());
                output.accept(ModItems.RAW_UKHA.get());
                output.accept(ModItems.UKHA.get());
                output.accept(ModItems.BLACK_CAVIAR.get());
                output.accept(ModItems.CAVIAR_BLINY.get());
                output.accept(ModItems.RAW_FISH_PIE.get());
                output.accept(ModItems.FISH_PIE.get());
                output.accept(ModItems.JELLIED_FISH.get());
                output.accept(ModItems.RAW_FISH_CUTLETS.get());
                output.accept(ModItems.FISH_CUTLETS.get());
                output.accept(ModItems.STROGANINA.get());
            }
    );

    public static final TabDef WEARABLES = new TabDef(
            "wearables",
            () -> ModWearables.USHANKA.get(),
            output -> {
                // Armor sets & warm winter wear
                output.accept(ModWearables.SANTA_HAT.get());
                output.accept(ModWearables.SANTA_COAT.get());
                output.accept(ModWearables.SANTA_TROUSERS.get());
                output.accept(ModWearables.SANTA_BOOTS.get());
                output.accept(ModWearables.KRAMPUS_HORN_CROWN.get());
                output.accept(ModWearables.KRAMPUS_PELT_CLOAK.get());
                output.accept(ModWearables.KRAMPUS_FUR_LEGGINGS.get());
                output.accept(ModWearables.KRAMPUS_HOOVES.get());
                output.accept(ModWearables.USHANKA.get());
                output.accept(ModWearables.SHUBA.get());
                output.accept(ModWearables.VALENKI.get());
                output.accept(ModWearables.BANYA_TOWEL.get());
                output.accept(ModWearables.UGLY_SWEATER.get());
                output.accept(ModWearables.REINDEER_ANTLERS.get());
                output.accept(ModWearables.ANTI_SURVEILLANCE_BEANIE.get());
                output.accept(ModWearables.FLUFFY_EARMUFFS.get());
                output.accept(ModWearables.SNOW_GOGGLES.get());
                output.accept(ModWearables.MISTLETOE_HEADBAND.get());
                output.accept(ModWearables.SNOWMAN_DISGUISE.get());
                output.accept(ModWearables.ICE_SKATES.get());
                output.accept(ModWearables.WOODEN_SKIS.get());
                output.accept(ModWearables.SNOWSHOES.get());
                output.accept(ModWearables.COZY_SLIPPERS.get());
                // Trinkets & sack
                output.accept(ModWearables.SANTAS_SACK.get());
                output.accept(ModWearables.RUDOLPH_NOSE.get());
                output.accept(ModWearables.KNIT_SCARF.get());
                output.accept(ModWearables.SNOW_GLOBE_PENDANT.get());
                output.accept(ModWearables.KARMA_BADGE.get());
                output.accept(ModWearables.KRAMPUS_BELL.get());
                output.accept(ModWearables.MITTENS.get());
                output.accept(ModWearables.CURSED_COAL_GLOVES.get());
                // Sweater stencils
                output.accept(ModWearables.STENCIL_SNOWFLAKE.get());
                output.accept(ModWearables.STENCIL_REINDEER.get());
                output.accept(ModWearables.STENCIL_CREEPER.get());
                output.accept(ModWearables.STENCIL_KRAMPUS.get());
                output.accept(ModWearables.STENCIL_EVIL_SNOWMAN.get());
                output.accept(ModWearables.STENCIL_CHRISTMAS_TREE.get());
                // Pet gear & costumes
                output.accept(ModWearables.JINGLE_COLLAR.get());
                output.accept(ModWearables.REINDEER_TACK.get());
                output.accept(ModWearables.HARNESS_BELLS.get());
                output.accept(ModWearables.DOG_REINDEER_COSTUME.get());
                output.accept(ModWearables.DOG_SANTA_COSTUME.get());
                output.accept(ModWearables.DOG_WINTER_PARKA.get());
                output.accept(ModWearables.DOG_HUSKY_VEST.get());
                output.accept(ModWearables.CAT_ELF_COSTUME.get());
                output.accept(ModWearables.CAT_KNIT_SWEATER.get());
                output.accept(ModWearables.CAT_SNOWMAN_COSTUME.get());
                output.accept(ModWearables.CAT_KRAMPUS_COSTUME.get());
            }
    );

    public static final TabDef TOOLS = new TabDef(
            "tools",
            () -> ModVehicles.SLED_ITEM.get(),
            output -> {
                // Banya sauna
                output.accept(ModItems.KAMENKA.get());
                output.accept(ModItems.BANYA_BENCH.get());
                output.accept(ModItems.USHAT.get());
                output.accept(ModItems.BANYA_DOOR.get());
                output.accept(ModItems.VENIK.get());
                output.accept(ModItems.OAK_VENIK.get());
                output.accept(ModItems.NETTLE_VENIK.get());
                // Tools & snow shovels
                output.accept(ModWearables.THERMOMETER.get());
                output.accept(ModItems.HAND_WARMER.get());
                output.accept(ModItems.ICE_CHISEL.get());
                output.accept(ModItems.SNOW_CHISEL.get());
                output.accept(ModItems.AURORA_BRUSH.get());
                output.accept(ModItems.SKI_POLES.get());
                output.accept(ModWearables.WOODEN_SKIS.get());
                output.accept(ModItems.WOODEN_SNOW_SHOVEL.get());
                output.accept(ModItems.STONE_SNOW_SHOVEL.get());
                output.accept(ModItems.IRON_SNOW_SHOVEL.get());
                output.accept(ModItems.GOLDEN_SNOW_SHOVEL.get());
                output.accept(ModItems.DIAMOND_SNOW_SHOVEL.get());
                output.accept(ModItems.NETHERITE_SNOW_SHOVEL.get());
                // Sleds & sleighs
                output.accept(ModWearables.SLED_BELLS.get());
                output.accept(ModVehicles.SLED_ITEM.get());
                output.accept(ModVehicles.LEDYANKA_ITEM.get());
                output.accept(ModVehicles.SLEIGH_ITEM.get());
                output.accept(ModVehicles.CHEST_SLEIGH_ITEM.get());
                output.accept(ModVehicles.TROIKA_ITEM.get());
                output.accept(ModVehicles.SANTA_SLEIGH_ITEM.get());
            }
    );

    public static final TabDef GIFTS = new TabDef(
            "gifts",
            () -> ModItems.GIFT_BOX.get(),
            output -> {
                // Gift boxes & wrapping paper
                output.accept(ModItems.GIFT_BOX.get());
                output.accept(ModItems.PAPER_GIFT_BOX.get());
                output.accept(ModItems.WOODEN_GIFT_BOX.get());
                output.accept(ModItems.IRON_GIFT_BOX.get());
                output.accept(ModItems.REINFORCED_GIFT_BOX.get());
                output.accept(ModItems.RED_WRAPPING_PAPER.get());
                output.accept(ModItems.GREEN_WRAPPING_PAPER.get());
                output.accept(ModItems.BLUE_WRAPPING_PAPER.get());
                output.accept(ModItems.GOLD_WRAPPING_PAPER.get());
                // Bosses, lore & weapons
                output.accept(ModItems.SANTAS_LEDGER.get());
                output.accept(ModItems.WINTER_ALMANAC.get());
                output.accept(ModItems.CURSED_COAL.get());
                output.accept(ModItems.ICICLE_SWORD.get());
                output.accept(ModItems.KRAMPUS_HORN.get());
                output.accept(ModWearables.KRAMPUS_FUR.get());
                output.accept(ModItems.POSOKH.get());
                output.accept(ModItems.EVIL_SNOWMAN_SPAWN_EGG.get());
                output.accept(ModItems.KRAMPUS_SPAWN_EGG.get());
                output.accept(ModItems.DED_MOROZ_SPAWN_EGG.get());
                output.accept(ModItems.FESTIVE_FEATHER.get());
                output.accept(ModItems.SHED_ANTLER.get());
                output.accept(ModItems.BULLFINCH_SPAWN_EGG.get());
                output.accept(ModItems.REINDEER_SPAWN_EGG.get());
                output.accept(ModItems.DOMOVOI_SPAWN_EGG.get());
                output.accept(ModItems.BANNIK_SPAWN_EGG.get());
                output.accept(ModItems.WIND_UP_KEY.get());
                output.accept(ModItems.NUTCRACKER.get());
                output.accept(ModItems.NUTCRACKER_SPAWN_EGG.get());
                output.accept(ModItems.FROSTLIGHT_SHARD.get());
                output.accept(ModItems.BLIZZ_WISP_SPAWN_EGG.get());
                output.accept(ModItems.FRIENDLY_SNOWMAN_SPAWN_EGG.get());
                output.accept(ModItems.WINTER_PEDDLER_SPAWN_EGG.get());
                output.accept(ModItems.MUSIC_ROLL_SLEIGH_WALTZ.get());
                output.accept(ModItems.MUSIC_ROLL_WINTER_BELL_CAROL.get());
                output.accept(ModItems.MUSIC_ROLL_SNOWSTORM_LULLABY.get());
                output.accept(ModItems.MUSIC_ROLL_HEARTH_POLKA.get());
                output.accept(ModItems.MUSIC_ROLL_MIDNIGHT_CHIMES.get());
                output.accept(ModItems.MUSIC_ROLL_TOY_SOLDIER_MARCH.get());
                output.accept(ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL.get());
                output.accept(ModItems.SPARKLER.get());
                output.accept(ModItems.CHRISTMAS_CRACKER.get());
                output.accept(ModWearables.PAPER_PARTY_CROWN.get());
                output.accept(ModItems.PAPER_SKY_LANTERN.get());
                output.accept(ModItems.HOCKEY_STICK.get());
                output.accept(ModItems.HOCKEY_PUCK.get());
                output.accept(ModItems.HOCKEY_GOAL.get());
                output.accept(ModItems.CURLING_STONE_RED.get());
                output.accept(ModItems.CURLING_STONE_BLUE.get());
                output.accept(ModItems.CURLING_HOUSE.get());
                output.accept(ModItems.REFEREE_WHISTLE.get());
                output.accept(ModItems.RINK_SCRAPER.get());
                output.accept(ModWearables.TEAM_FLAG_RED.get());
                output.accept(ModWearables.TEAM_FLAG_BLUE.get());
                output.accept(ModWearables.HOCKEY_HELMET_RED.get());
                output.accept(ModWearables.HOCKEY_HELMET_BLUE.get());
                output.accept(ModWearables.HOCKEY_JERSEY_RED.get());
                output.accept(ModWearables.HOCKEY_JERSEY_BLUE.get());
                output.accept(ModWearables.HOCKEY_PADS_RED.get());
                output.accept(ModWearables.HOCKEY_PADS_BLUE.get());
                output.accept(ModWearables.HOCKEY_GLOVES_RED.get());
                output.accept(ModWearables.HOCKEY_GLOVES_BLUE.get());
                output.accept(ModItems.WISHLIST_LETTER.get());
            }
    );

    private static final List<TabDef> ALL = List.of(DECOR, FOOD, FISHING, WEARABLES, TOOLS, GIFTS);

    private ModCreativeTabs() {}

    public static List<TabDef> entries() {
        return ALL;
    }

    public static CreativeModeTab buildTab(TabDef def) {
        return Services.PLATFORM.createCreativeTabBuilder()
                .title(Component.translatable("itemGroup.christmassurvival." + def.id()))
                .icon(() -> new ItemStack(def.icon().get()))
                .displayItems((params, output) -> def.populator().accept(output))
                .build();
    }
}
