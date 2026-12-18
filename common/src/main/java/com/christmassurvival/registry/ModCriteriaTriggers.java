package com.christmassurvival.registry;

import com.christmassurvival.advancement.WinterEventTrigger;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Custom advancement criterion triggers and typed event IDs for Pillar V's 122-advancement progression.
 */
public final class ModCriteriaTriggers {
    public static Supplier<WinterEventTrigger> WINTER_EVENT;

    // --- Branch 1: Cold, Shelter & Greenhouses ---
    public static final String DRY_CLOTHES = "dry_clothes";
    public static final String SURVIVE_BLIZZARD = "survive_blizzard";
    public static final String CALM_AFTER_BLIZZARD = "calm_after_blizzard";
    public static final String GREENHOUSE_HEATER_LIT = "greenhouse_heater_lit";

    // --- Branch 2: Firewood, Pech Kitchen & Cellar ---
    public static final String CHOP_FIREWOOD = "chop_firewood";
    public static final String RHYTHM_CHOP = "rhythm_chop";
    public static final String PECH_SMOKY = "pech_smoky";
    public static final String PECH_LIT = "pech_lit";
    public static final String PECH_BAKE_BORSCHT = "pech_bake_borscht";
    public static final String PECH_SLEEP = "pech_sleep";
    public static final String SAMOVAR_TEA = "samovar_tea";
    public static final String ICE_CELLAR_VAULT = "ice_cellar_vault";

    // --- Branch 3: Banya, Veniks & Prorub ---
    public static final String BANYA_ROUND_1 = "banya_round_1";
    public static final String BANYA_HONEY = "banya_honey";
    public static final String BANYA_LYOGKIY_PAR = "banya_lyogkiy_par";
    public static final String BLACK_BANYA_SURVIVED = "black_banya_survived";
    public static final String PRORUB_PLUNGE = "prorub_plunge";
    public static final String BANYA_PRORUB_COMBO = "banya_prorub_combo";
    public static final String KRESHCHENIE_PLUNGE = "kreshchenie_plunge";

    // --- Branch 4: Ice Fishing, Sports & Sleds ---
    public static final String ICE_HOLE_DRILLED = "ice_hole_drilled";
    public static final String ZHERLITSA_CAUGHT = "zherlitsa_caught";
    public static final String FISH_CAUGHT_PERCH = "fish_caught_perch";
    public static final String FISH_CAUGHT_FROST_SMELT = "fish_caught_frost_smelt";
    public static final String FISH_CAUGHT_PIKE = "fish_caught_pike";
    public static final String FISH_CAUGHT_BURBOT = "fish_caught_burbot";
    public static final String FISH_CAUGHT_STURGEON = "fish_caught_sturgeon";
    public static final String TROPHY_STURGEON_MOUNTED = "trophy_sturgeon_mounted";
    public static final String SKI_POLE_PUSH = "ski_pole_push";
    public static final String RINK_RESURFACED = "rink_resurfaced";
    public static final String HOCKEY_SLAPSHOT = "hockey_slapshot";
    public static final String HOCKEY_GOAL_SCORED = "hockey_goal_scored";
    public static final String CURLING_END_SCORED = "curling_end_scored";
    public static final String GORKA_RIDE = "gorka_ride";
    public static final String HITCH_DOG_TEAM = "hitch_dog_team";
    public static final String HITCH_DOG_TEAM_FULL = "hitch_dog_team_full";
    public static final String HITCH_TROIKA = "hitch_troika";
    public static final String FLY_SANTA_SLEIGH = "fly_santa_sleigh";

    // --- Branch 5: Sculpting, Wildlife, Folklore, Lights & Rituals ---
    public static final String SCULPTURE_CARVED = "sculpture_carved";
    public static final String VOXEL_CARVED = "voxel_carved";
    public static final String FEED_WINTER_BIRDS = "feed_winter_birds";
    public static final String REINDEER_TAMED = "reindeer_tamed";
    public static final String BEFRIEND_HEARTH_SPIRIT = "befriend_hearth_spirit";
    public static final String NUTCRACKER_WOUND = "nutcracker_wound";
    public static final String BUILD_SNOWMAN = "build_snowman";
    public static final String YOLOCHKA_GORI = "yolochka_gori";
    public static final String GARLAND_LINKED = "garland_linked";
    public static final String GRAMOPHONE_SYNC = "gramophone_sync";
    public static final String CRACKER_POPPED = "cracker_popped";
    public static final String SKY_LANTERN_RELEASED = "sky_lantern_released";
    public static final String ADVENT_DOOR_OPENED = "advent_door_opened";
    public static final String MIDNIGHT_CHIMES_TOAST = "midnight_chimes_toast";
    public static final String MASLENITSA_IGNITED = "maslenitsa_ignited";
    public static final String MASLENITSA_SPRING_THAW = "maslenitsa_spring_thaw";

    // --- Tab 2: Naughty or Nice ---
    public static final String NICE_DEED_EARNED = "nice_deed_earned";
    public static final String WISHLIST_MAILED = "wishlist_mailed";
    public static final String SHARE_WARM_DRINK = "share_warm_drink";
    public static final String RESCUE_FROZEN_MOB = "rescue_frozen_mob";
    public static final String WARM_STRANGER = "warm_stranger";
    public static final String RESTORE_VILLAGE_TREE = "restore_village_tree";
    public static final String KUTIA_EVE = "kutia_eve";
    public static final String PITKA_COIN = "pitka_coin";
    public static final String HOST_FEAST = "host_feast";
    public static final String TIER_NICE = "tier_nice";
    public static final String NICE_GIFT_OPENED = "nice_gift_opened";
    public static final String MOROZKO_PASSED = "morozko_passed";
    public static final String TIER_SAINT = "tier_saint";

    public static final String NAUGHTY_DEED_EARNED = "naughty_deed_earned";
    public static final String PETTY_SIN_RECORDED = "petty_sin_recorded";
    public static final String SHOVE_INTO_THIN_ICE = "shove_into_thin_ice";
    public static final String EXTINGUISH_VILLAGE_HEARTH = "extinguish_village_hearth";
    public static final String GIFT_TRAP_SET = "gift_trap_set";
    public static final String REGIFT_FRUITCAKE = "regift_fruitcake";
    public static final String REGIFT_COAL = "regift_coal";
    public static final String IMPERSONATE_SANTA = "impersonate_santa";
    public static final String TIER_NAUGHTY = "tier_naughty";
    public static final String TIER_WAR_CRIMINAL = "tier_war_criminal";
    public static final String KRAMPUS_DEFEATED = "krampus_defeated";

    public static final Set<String> ALL_EVENT_IDS = Set.of(
            DRY_CLOTHES, SURVIVE_BLIZZARD, CALM_AFTER_BLIZZARD, GREENHOUSE_HEATER_LIT,
            CHOP_FIREWOOD, RHYTHM_CHOP, PECH_SMOKY, PECH_LIT, PECH_BAKE_BORSCHT, PECH_SLEEP, SAMOVAR_TEA, ICE_CELLAR_VAULT,
            BANYA_ROUND_1, BANYA_HONEY, BANYA_LYOGKIY_PAR, BLACK_BANYA_SURVIVED, PRORUB_PLUNGE, BANYA_PRORUB_COMBO, KRESHCHENIE_PLUNGE,
            ICE_HOLE_DRILLED, ZHERLITSA_CAUGHT,
            FISH_CAUGHT_PERCH, FISH_CAUGHT_FROST_SMELT, FISH_CAUGHT_PIKE, FISH_CAUGHT_BURBOT, FISH_CAUGHT_STURGEON,
            TROPHY_STURGEON_MOUNTED, SKI_POLE_PUSH, RINK_RESURFACED, HOCKEY_SLAPSHOT, HOCKEY_GOAL_SCORED, CURLING_END_SCORED,
            GORKA_RIDE, HITCH_DOG_TEAM, HITCH_DOG_TEAM_FULL, HITCH_TROIKA, FLY_SANTA_SLEIGH,
            SCULPTURE_CARVED, VOXEL_CARVED, FEED_WINTER_BIRDS, REINDEER_TAMED, BEFRIEND_HEARTH_SPIRIT,
            NUTCRACKER_WOUND, BUILD_SNOWMAN, YOLOCHKA_GORI, GARLAND_LINKED, GRAMOPHONE_SYNC,
            CRACKER_POPPED, SKY_LANTERN_RELEASED, ADVENT_DOOR_OPENED, MIDNIGHT_CHIMES_TOAST,
            MASLENITSA_IGNITED, MASLENITSA_SPRING_THAW,
            NICE_DEED_EARNED, WISHLIST_MAILED, SHARE_WARM_DRINK, RESCUE_FROZEN_MOB, WARM_STRANGER,
            RESTORE_VILLAGE_TREE, KUTIA_EVE, PITKA_COIN, HOST_FEAST, TIER_NICE, NICE_GIFT_OPENED, MOROZKO_PASSED, TIER_SAINT,
            NAUGHTY_DEED_EARNED, PETTY_SIN_RECORDED, SHOVE_INTO_THIN_ICE, EXTINGUISH_VILLAGE_HEARTH,
            GIFT_TRAP_SET, REGIFT_FRUITCAKE, REGIFT_COAL, IMPERSONATE_SANTA, TIER_NAUGHTY, TIER_WAR_CRIMINAL, KRAMPUS_DEFEATED
    );

    private ModCriteriaTriggers() {}

    public static WinterEventTrigger createWinterEvent() {
        return new WinterEventTrigger();
    }
}
