package com.christmassurvival.tree;

public enum StarTier {
    SMALL_STAR("small_star", 8),
    GOLDEN_STAR("golden_star", 12),
    GRAND_STAR("grand_star", 16),
    RED_STAR("red_star", 0);

    private final String id;
    private final int deliveryRadiusBonus;

    StarTier(String id, int deliveryRadiusBonus) {
        this.id = id;
        this.deliveryRadiusBonus = deliveryRadiusBonus;
    }

    public String getId() {
        return id;
    }

    public int getDeliveryRadiusBonus() {
        return deliveryRadiusBonus;
    }

    public int getDeliveryRadiusBonus(TreeStage stage) {
        if (this == RED_STAR) {
            return stage.getRequiredStarTier().getDeliveryRadiusBonus();
        }
        return deliveryRadiusBonus;
    }

    public boolean fits(TreeStage stage) {
        return this == RED_STAR || this == stage.getRequiredStarTier();
    }

    public boolean countsAsGrandFor(TreeStage stage) {
        return this == GRAND_STAR || (this == RED_STAR && stage.getRequiredStarTier() == GRAND_STAR);
    }

    public String getTranslationKey() {
        return "item.christmassurvival." + id;
    }

    public static StarTier byId(String id) {
        for (StarTier tier : values()) {
            if (tier.id.equals(id)) return tier;
        }
        return SMALL_STAR;
    }
}
