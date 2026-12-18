package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.item.AuroraBrushItem;
import com.christmassurvival.sculpt.PaintBrush;
import com.christmassurvival.sculpt.Pigment;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** Palette settings only. The server computes every stroke from the actual use-on interaction. */
public record SelectPaintPayload(InteractionHand hand, Pigment pigment, PaintBrush brush) implements CustomPacketPayload {
    public static final Type<SelectPaintPayload> TYPE = new Type<>(ChristmasSurvival.id("select_paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectPaintPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.hand);
                buf.writeEnum(p.pigment);
                buf.writeEnum(p.brush);
            },
            buf -> new SelectPaintPayload(buf.readEnum(InteractionHand.class), buf.readEnum(Pigment.class),
                    buf.readEnum(PaintBrush.class)));

    public void handle(ServerPlayer player) {
        if (!player.isSpectator()) AuroraBrushItem.select(player.getItemInHand(hand), pigment, brush);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
