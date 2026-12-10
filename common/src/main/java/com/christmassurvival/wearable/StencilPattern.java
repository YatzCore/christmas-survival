package com.christmassurvival.wearable;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.function.IntFunction;

/** Ugly Sweater pattern layers. Three layers of the same pattern unlock its full-set bonus. */
public enum StencilPattern implements StringRepresentable {
    SNOWFLAKE(0),
    REINDEER(1),
    CREEPER(2),
    KRAMPUS(3),
    EVIL_SNOWMAN(4),
    CHRISTMAS_TREE(5);

    public static final Codec<StencilPattern> CODEC = StringRepresentable.fromEnum(StencilPattern::values);
    private static final IntFunction<StencilPattern> BY_ID = ByIdMap.continuous(StencilPattern::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, StencilPattern> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, StencilPattern::id);

    private final int id;

    StencilPattern(int id) {
        this.id = id;
    }

    public int id() { return id; }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String stencilItemId() {
        return "sweater_stencil_" + getSerializedName();
    }

    public String translationKey() {
        return "pattern.christmassurvival." + getSerializedName();
    }
}
