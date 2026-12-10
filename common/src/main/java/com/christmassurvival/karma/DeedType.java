package com.christmassurvival.karma;

import org.jetbrains.annotations.Nullable;

public enum DeedType {
    // --- SINS (NAUGHTY) ---
    VILLAGER_BOXED("villager_boxed", -35, 0, true),
    FLOATING_TREE("floating_tree", -25, 0, true),
    KILL_BABY_ANIMAL("kill_baby_animal", -40, 0, true),
    STEAL_VILLAGE_CROPS("steal_village_crops", -15, 20 * 3, false),
    HARM_VILLAGER("harm_villager", -30, 20 * 3, true),
    KILL_VILLAGER("kill_villager", -80, 0, true),
    KILL_PET("kill_pet", -60, 0, true),
    VANDALIZE_VILLAGE("vandalize_village", -20, 0, false),
    KILL_WANDERING_TRADER("kill_wandering_trader", -30, 0, true),
    TRAMPLE_CROPS("trample_crops", -15, 20 * 3, false),
    ECOLOGICAL_CRIME("ecological_crime", -35, 0, true),
    EVICT_VILLAGER("evict_villager", -20, 20 * 5, false),
    ARSON("arson", -35, 20 * 5, true),
    RECKLESS_TNT("reckless_tnt", -45, 20 * 5, true),
    // Wearable penalties: fixed value, recorded at most once per in-game day (cooldown 24000)
    SUSPICIOUS_BEHAVIOR("suspicious_behavior", -10, 24000, false),
    IMPERSONATE_SANTA("impersonate_santa", -30, 24000, true),
    GIFT_TRAP("gift_trap", -35, 20 * 30, true),
    STEAL_GIFT("steal_gift", -25, 20 * 10, false),

    // --- GOOD DEEDS (NICE) ---
    FEED_ANIMAL("feed_animal", 10, 20 * 5, false),
    PLANT_SAPLING("plant_sapling", 8, 20 * 5, false),
    FAIR_TRADE("fair_trade", 15, 20 * 3, false),
    CURE_VILLAGER("cure_villager", 50, 20 * 10, false),
    REPLANT_CROPS("replant_crops", 6, 20 * 5, false),
    LEAVE_TREATS("leave_treats", 20, 20 * 10, false),
    TAME_PET("tame_pet", 25, 20 * 5, false),
    BUILD_GOLEM("build_golem", 30, 20 * 10, false),
    HELP_WILDLIFE("help_wildlife", 10, 20 * 5, false),
    DECORATE_TREE("decorate_tree", 40, 0, false),
    GIVE_NICE_GIFT("give_nice_gift", 20, 20 * 60, false),
    RESCUE_FROZEN_MOB("rescue_frozen_mob", 25, 20 * 10, false),
    SHARE_WARM_DRINK("share_warm_drink", 15, 20 * 15, false),
    REGIFT_FRUITCAKE("regift_fruitcake", -10, 20 * 30, false),
    CHRISTMAS_EVE_KUTIA("christmas_eve_kutia", 15, 24000, false),
    EPIPHANY_PLUNGE("epiphany_plunge", 25, 24000, false),
    STEAM_A_FRIEND("steam_a_friend", 10, 20 * 60, false),
    MOROZKO_PASSED("morozko_passed", 35, 24000, false),
    RUDE_TO_MOROZ("rude_to_moroz", -30, 1200, true),
    CATCH_AND_RELEASE("catch_and_release", 10, 20 * 10, false),

    // --- SYSTEM / DEBT RELIEF / ADMIN ---
    DEBT_PAID_COAL("debt_paid_coal", 40, 0, false),
    DEBT_PAID_RAID("debt_paid_raid", 80, 0, false),
    DEBT_PAID_KRAMPUS("debt_paid_krampus", 120, 0, false),
    MANUAL_ADJUSTMENT("manual_adjustment", 0, 0, false);

    private final String id;
    private final int defaultDelta;
    private final int cooldownTicks;
    private final boolean majorSin;

    DeedType(String id, int defaultDelta, int cooldownTicks, boolean majorSin) {
        this.id = id;
        this.defaultDelta = defaultDelta;
        this.cooldownTicks = cooldownTicks;
        this.majorSin = majorSin;
    }

    public String getId() {
        return id;
    }

    public int getDefaultDelta() {
        return defaultDelta;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public boolean isMajorSin() {
        return majorSin;
    }

    public String getTranslationKey() {
        return "deed.christmassurvival." + id;
    }

    @Nullable
    public static DeedType byId(String id) {
        for (DeedType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
