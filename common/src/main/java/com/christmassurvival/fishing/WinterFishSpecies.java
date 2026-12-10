package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModItems;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * The five cold-water winter fish species caught through ice holes in Christmas Survival.
 */
public enum WinterFishSpecies {
    PERCH("perch", 1, 0.15f, 1.80f, 1.10f, 1.10f, 0.72f),
    FROST_SMELT("frost_smelt", 1, 0.05f, 0.25f, 0.18f, 99.0f, 0.50f),
    PIKE("pike", 2, 1.20f, 12.50f, 6.50f, 4.50f, 0.95f),
    BURBOT("burbot", 3, 0.80f, 7.50f, 4.20f, 3.00f, 0.90f),
    STURGEON("sturgeon", 4, 4.50f, 28.00f, 15.00f, 0.0f, 1.20f);

    private final String id;
    private final int minDepth;
    private final float minWeightKg;
    private final float maxWeightKg;
    private final float trophyThresholdKg;
    private final float tugThresholdKg;
    private final float tugDifficulty;

    WinterFishSpecies(String id, int minDepth, float minWeightKg, float maxWeightKg,
                      float trophyThresholdKg, float tugThresholdKg, float tugDifficulty) {
        this.id = id;
        this.minDepth = minDepth;
        this.minWeightKg = minWeightKg;
        this.maxWeightKg = maxWeightKg;
        this.trophyThresholdKg = trophyThresholdKg;
        this.tugThresholdKg = tugThresholdKg;
        this.tugDifficulty = tugDifficulty;
    }

    public String id() { return id; }
    public int minDepth() { return minDepth; }
    public float minWeightKg() { return minWeightKg; }
    public float maxWeightKg() { return maxWeightKg; }
    public float trophyThresholdKg() { return trophyThresholdKg; }
    public float tugThresholdKg() { return tugThresholdKg; }
    public float tugDifficulty() { return tugDifficulty; }

    public String translationKey() {
        return "item.christmassurvival." + id;
    }

    @Nullable
    public static WinterFishSpecies byId(String id) {
        if (id == null) return null;
        for (WinterFishSpecies s : values()) {
            if (s.id.equals(id)) return s;
        }
        return null;
    }

    public Item toItem() {
        return switch (this) {
            case PERCH -> ModItems.PERCH.get();
            case FROST_SMELT -> ModItems.FROST_SMELT.get();
            case PIKE -> ModItems.PIKE.get();
            case BURBOT -> ModItems.BURBOT.get();
            case STURGEON -> ModItems.STURGEON.get();
        };
    }
}
