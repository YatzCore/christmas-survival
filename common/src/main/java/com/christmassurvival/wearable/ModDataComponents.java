package com.christmassurvival.wearable;

import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.UUID;
import java.util.function.Supplier;

/** Item data components used by the wearables. Loaders register the types and bind the suppliers. */
public final class ModDataComponents {
    public static Supplier<DataComponentType<PinnedTrinkets>> PINNED_TRINKETS;
    public static Supplier<DataComponentType<SweaterPattern>> SWEATER_PATTERN;
    /** Light group a pair of antlers or a light-strung chest piece follows. */
    public static Supplier<DataComponentType<UUID>> LIGHT_LINK;
    public static Supplier<DataComponentType<Boolean>> LIGHT_STRUNG;
    /** A sled item that carries Sled Bells (kept when the sled is broken back into an item). */
    public static Supplier<DataComponentType<Boolean>> SLED_BELLS;
    /** Packed contents, wrap style, and labels for player-craftable gift boxes. */
    public static Supplier<DataComponentType<com.christmassurvival.gift.GiftPayload>> GIFT_PAYLOAD;
    /** Rolled weight, trophy badge, and angler name on caught winter fish. */
    public static Supplier<DataComponentType<com.christmassurvival.fishing.FishCatchData>> FISH_CATCH;
    /** Species, weight, trophy, angler, and cure mode preserved on cooked/cured winter fish. */
    public static Supplier<DataComponentType<com.christmassurvival.fishing.CookedFishData>> COOKED_FISH;

    private ModDataComponents() {}

    public static DataComponentType<PinnedTrinkets> createPinnedTrinkets() {
        return DataComponentType.<PinnedTrinkets>builder()
                .persistent(PinnedTrinkets.CODEC)
                .networkSynchronized(PinnedTrinkets.STREAM_CODEC)
                .cacheEncoding()
                .build();
    }

    public static DataComponentType<SweaterPattern> createSweaterPattern() {
        return DataComponentType.<SweaterPattern>builder()
                .persistent(SweaterPattern.CODEC)
                .networkSynchronized(SweaterPattern.STREAM_CODEC)
                .build();
    }

    public static DataComponentType<UUID> createLightLink() {
        return DataComponentType.<UUID>builder()
                .persistent(UUIDUtil.CODEC)
                .networkSynchronized(UUIDUtil.STREAM_CODEC)
                .build();
    }

    public static DataComponentType<Boolean> createLightStrung() {
        return DataComponentType.<Boolean>builder()
                .persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL)
                .build();
    }

    /** Wet felt (valenki, mittens): keeps no warmth until dried in a stove's niche. */
    public static Supplier<DataComponentType<Boolean>> WET;

    public static DataComponentType<Boolean> createWet() {
        return DataComponentType.<Boolean>builder()
                .persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL)
                .build();
    }

    public static DataComponentType<Boolean> createSledBells() {
        return DataComponentType.<Boolean>builder()
                .persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL)
                .build();
    }

    public static DataComponentType<com.christmassurvival.gift.GiftPayload> createGiftPayload() {
        return DataComponentType.<com.christmassurvival.gift.GiftPayload>builder()
                .persistent(com.christmassurvival.gift.GiftPayload.CODEC)
                .networkSynchronized(com.christmassurvival.gift.GiftPayload.STREAM_CODEC)
                .build();
    }

    public static DataComponentType<com.christmassurvival.fishing.FishCatchData> createFishCatch() {
        return DataComponentType.<com.christmassurvival.fishing.FishCatchData>builder()
                .persistent(com.christmassurvival.fishing.FishCatchData.CODEC)
                .networkSynchronized(com.christmassurvival.fishing.FishCatchData.STREAM_CODEC)
                .build();
    }

    public static DataComponentType<com.christmassurvival.fishing.CookedFishData> createCookedFish() {
        return DataComponentType.<com.christmassurvival.fishing.CookedFishData>builder()
                .persistent(com.christmassurvival.fishing.CookedFishData.CODEC)
                .networkSynchronized(com.christmassurvival.fishing.CookedFishData.STREAM_CODEC)
                .build();
    }
}
