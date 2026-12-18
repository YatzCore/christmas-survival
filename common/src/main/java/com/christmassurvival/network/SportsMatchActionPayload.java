package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S action from the interactive Ice Sports Scoreboard GUI (join team, start/reset match, faceoff, curling end). */
public record SportsMatchActionPayload(int actionId) implements CustomPacketPayload {
    public static final int ACTION_JOIN_RED = 0;
    public static final int ACTION_JOIN_BLUE = 1;
    public static final int ACTION_LEAVE_TEAM = 2;
    public static final int ACTION_TOGGLE_MODE = 3;
    public static final int ACTION_START_3M = 4;
    public static final int ACTION_START_5M = 5;
    public static final int ACTION_PAUSE_RESUME = 6;
    public static final int ACTION_RESET = 7;
    public static final int ACTION_ADD_RED = 8;
    public static final int ACTION_ADD_BLUE = 9;
    public static final int ACTION_DROP_PUCK = 10;
    public static final int ACTION_SCORE_CURLING_END = 11;
    public static final int ACTION_RESURFACE_RINK = 12;

    public static final Type<SportsMatchActionPayload> TYPE =
            new Type<>(ChristmasSurvival.id("sports_match_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SportsMatchActionPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SportsMatchActionPayload decode(RegistryFriendlyByteBuf buf) {
            return new SportsMatchActionPayload(buf.readVarInt());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SportsMatchActionPayload p) {
            buf.writeVarInt(p.actionId);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
