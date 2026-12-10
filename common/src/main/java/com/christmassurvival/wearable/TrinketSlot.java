package com.christmassurvival.wearable;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.Locale;
import java.util.function.IntFunction;

/**
 * Where a trinket goes: its Accessories slot name, and the armor slot it can be pinned onto when
 * Accessories is not installed. One trinket per category per armor piece.
 */
public enum TrinketSlot implements StringRepresentable {
    FACE(0, "face", EquipmentSlot.HEAD),
    NECKLACE(1, "necklace", EquipmentSlot.CHEST),
    CHARM(2, "charm", EquipmentSlot.CHEST),
    HAND(3, "hand", EquipmentSlot.CHEST),
    BACK(4, "back", EquipmentSlot.CHEST);

    public static final Codec<TrinketSlot> CODEC = StringRepresentable.fromEnum(TrinketSlot::values);
    private static final IntFunction<TrinketSlot> BY_ID = ByIdMap.continuous(TrinketSlot::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, TrinketSlot> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, TrinketSlot::id);

    private final int id;
    private final String accessoriesSlot;
    private final EquipmentSlot pinTarget;

    TrinketSlot(int id, String accessoriesSlot, EquipmentSlot pinTarget) {
        this.id = id;
        this.accessoriesSlot = accessoriesSlot;
        this.pinTarget = pinTarget;
    }

    public int id() { return id; }

    /** Slot name in the Accessories mod ({@code accessories:<name>} tag). */
    public String accessoriesSlot() { return accessoriesSlot; }

    /** The armor slot whose item can carry this trinket as a pin. */
    public EquipmentSlot pinTarget() { return pinTarget; }

    /** Can a trinket of this category be pinned onto armor worn in {@code armorSlot}? */
    public boolean canPinOnto(EquipmentSlot armorSlot) {
        return this != BACK && pinTarget == armorSlot;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
