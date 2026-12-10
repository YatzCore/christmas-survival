package com.christmassurvival.tree;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

public enum TreeStage implements StringRepresentable {
    POTTED("potted", 1, 10, StarTier.SMALL_STAR, 1, 0.34f),
    SMALL("small", 2, 14, StarTier.SMALL_STAR, 1, 0.68f),
    MEDIUM("medium", 3, 18, StarTier.GOLDEN_STAR, 2, 1.02f),
    BIG("big", 5, 22, StarTier.GRAND_STAR, 2, 1.42f),
    HUGE("huge", 7, 28, StarTier.GRAND_STAR, 3, 1.88f);

    public static final Codec<TreeStage> CODEC = StringRepresentable.fromEnum(TreeStage::values);

    private final String id;
    private final int heightBlocks;
    private final int baseDeliveryRadius;
    private final StarTier requiredStarTier;
    private final int saplingDropCount;
    private final float canopyRadius;

    TreeStage(String id, int heightBlocks, int baseDeliveryRadius, StarTier requiredStarTier, int saplingDropCount, float canopyRadius) {
        this.id = id;
        this.heightBlocks = heightBlocks;
        this.baseDeliveryRadius = baseDeliveryRadius;
        this.requiredStarTier = requiredStarTier;
        this.saplingDropCount = saplingDropCount;
        this.canopyRadius = canopyRadius;
    }

    public String getId() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public int getHeightBlocks() {
        return heightBlocks;
    }

    public int getBaseDeliveryRadius() {
        return baseDeliveryRadius;
    }

    public StarTier getRequiredStarTier() {
        return requiredStarTier;
    }

    public int getSaplingDropCount() {
        return saplingDropCount;
    }

    /** Radius (in blocks, from the trunk centre) of the lowest bough whorl, before bough length jitter. */
    public float getCanopyRadius() {
        return canopyRadius;
    }

    /**
     * Furthest horizontal reach of any foliage or hanging decoration from the trunk centre.
     * Boughs are jittered up to 1.08x and their tips extend to 1.02x of that, plus room for ornaments.
     */
    public float getCanopyReach() {
        return canopyRadius * 1.12f + 0.06f;
    }

    public String getTranslationKey() {
        return "tree.christmassurvival.stage." + id;
    }

    @Nullable
    public TreeStage nextBoneMealStage() {
        return switch (this) {
            case SMALL -> MEDIUM;
            case MEDIUM -> BIG;
            default -> null;
        };
    }

    public static TreeStage byId(String id) {
        for (TreeStage stage : values()) {
            if (stage.id.equals(id)) return stage;
        }
        return SMALL;
    }
}
