package com.christmassurvival.gift;

import java.util.Locale;

/**
 * Material tiers for player-craftable gift boxes.
 * Higher tiers unlock larger item capacity, mob capture, and hazardous block payloads.
 */
public enum GiftBoxTier {
    PAPER("paper_gift_box", 1, false, false, false, false, false),
    WOODEN("wooden_gift_box", 9, true, false, false, false, false),
    IRON("iron_gift_box", 9, true, true, true, false, false),
    REINFORCED("reinforced_gift_box", 9, true, true, true, true, true);

    private final String id;
    private final int itemSlots;
    private final boolean allowsPassiveMobs;
    private final boolean allowsHostileMobs;
    private final boolean allowsStandardHazards;
    private final boolean allowsExtremeHazards;
    private final boolean fireResistant;

    GiftBoxTier(String id, int itemSlots, boolean allowsPassiveMobs, boolean allowsHostileMobs,
                boolean allowsStandardHazards, boolean allowsExtremeHazards, boolean fireResistant) {
        this.id = id;
        this.itemSlots = itemSlots;
        this.allowsPassiveMobs = allowsPassiveMobs;
        this.allowsHostileMobs = allowsHostileMobs;
        this.allowsStandardHazards = allowsStandardHazards;
        this.allowsExtremeHazards = allowsExtremeHazards;
        this.fireResistant = fireResistant;
    }

    public String getId() {
        return id;
    }

    public int getItemSlots() {
        return itemSlots;
    }

    public boolean allowsPassiveMobs() {
        return allowsPassiveMobs;
    }

    public boolean allowsHostileMobs() {
        return allowsHostileMobs;
    }

    public boolean allowsStandardHazards() {
        return allowsStandardHazards;
    }

    public boolean allowsExtremeHazards() {
        return allowsExtremeHazards;
    }

    public boolean isFireResistant() {
        return fireResistant;
    }

    public boolean allowsAnyHazard() {
        return allowsStandardHazards || allowsExtremeHazards;
    }

    public boolean supportsHazard(GiftHazardType hazard) {
        if (hazard == null) return false;
        return hazard.isExtreme() ? allowsExtremeHazards : allowsStandardHazards;
    }

    public static GiftBoxTier byId(String id) {
        if (id == null) return PAPER;
        String lower = id.toLowerCase(Locale.ROOT);
        for (GiftBoxTier tier : values()) {
            if (tier.id.equals(lower) || tier.name().equalsIgnoreCase(lower)) {
                return tier;
            }
        }
        return PAPER;
    }
}
