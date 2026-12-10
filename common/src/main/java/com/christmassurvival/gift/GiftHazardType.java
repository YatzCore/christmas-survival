package com.christmassurvival.gift;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Trap/hazard block or entity payloads that can be sealed inside Iron or Reinforced gift boxes.
 */
public enum GiftHazardType implements StringRepresentable {
    PRIMED_TNT("primed_tnt", false, false, 60),
    FALLING_ANVIL("falling_anvil", false, false, 0),
    WATER("water", false, true, 0),
    POWDER_SNOW("powder_snow", false, true, 0),
    COBWEB("cobweb", false, false, 0),
    LAVA("lava", true, true, 0),
    SHORT_FUSE_TNT("short_fuse_tnt", true, false, 25),
    FIRE_CHARGE("fire_charge", true, false, 0);

    public static final Codec<GiftHazardType> CODEC = StringRepresentable.fromEnum(GiftHazardType::values);

    private final String id;
    private final boolean extreme;
    private final boolean returnsEmptyBucket;
    private final int tntFuseTicks;

    GiftHazardType(String id, boolean extreme, boolean returnsEmptyBucket, int tntFuseTicks) {
        this.id = id;
        this.extreme = extreme;
        this.returnsEmptyBucket = returnsEmptyBucket;
        this.tntFuseTicks = tntFuseTicks;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getId() {
        return id;
    }

    /** Extreme hazards require a Reinforced Gift Box; standard hazards require Iron or higher. */
    public boolean isExtreme() {
        return extreme;
    }

    public boolean returnsEmptyBucket() {
        return returnsEmptyBucket;
    }

    public int getTntFuseTicks() {
        return tntFuseTicks;
    }

    public String getTranslationKey() {
        return "gift.christmassurvival.hazard." + id;
    }

    @Nullable
    public static GiftHazardType byId(String id) {
        if (id == null || id.isEmpty()) return null;
        String lower = id.toLowerCase(Locale.ROOT);
        for (GiftHazardType type : values()) {
            if (type.id.equals(lower)) {
                return type;
            }
        }
        return null;
    }
}
