package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: the local player's banya state for the heat HUD. Sent when it changes; all zeros means the
 * player has left the banya and the HUD fades out. {@code roomC} is the air temperature of the banya room the player
 * is in (°C), 0 outside one.
 */
public record SyncBanyaPayload(float heat, byte steam, byte rounds, int flags, byte roomC) implements CustomPacketPayload {
    public static final int HONEY = 1, TOWEL = 2, SEATED = 4, CONTRAST = 8, UPPER_SHELF = 16, TEA = 32, RESTED = 64,
            /** The room is losing its heat (open door, a hole, or too big for the stove). */
            LEAKY = 128;
    public static final SyncBanyaPayload NONE = new SyncBanyaPayload(0f, (byte) 0, (byte) 0, 0, (byte) 0);
    public static final Type<SyncBanyaPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_banya"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncBanyaPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncBanyaPayload decode(RegistryFriendlyByteBuf buf) {
            return new SyncBanyaPayload(ByteBufCodecs.FLOAT.decode(buf), buf.readByte(), buf.readByte(), buf.readVarInt(), buf.readByte());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncBanyaPayload p) {
            ByteBufCodecs.FLOAT.encode(buf, p.heat());
            buf.writeByte(p.steam());
            buf.writeByte(p.rounds());
            buf.writeVarInt(p.flags());
            buf.writeByte(p.roomC());
        }
    };

    public boolean has(int flag) {
        return (flags & flag) != 0;
    }

    /** Close enough that re-sending would change nothing visible. */
    public boolean sameAs(SyncBanyaPayload o) {
        return o != null && Math.abs(heat - o.heat) < 0.5f && steam == o.steam && rounds == o.rounds && flags == o.flags && roomC == o.roomC;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
