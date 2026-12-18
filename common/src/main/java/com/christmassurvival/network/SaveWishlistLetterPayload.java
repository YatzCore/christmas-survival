package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.delivery.WishlistTheme;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

/** Client -> Server packet signing a Wishlist Letter with theme and wish note. */
public record SaveWishlistLetterPayload(int handOrdinal, int themeOrdinal, String note) implements CustomPacketPayload {
    public static final Type<SaveWishlistLetterPayload> TYPE = new Type<>(ChristmasSurvival.id("save_wishlist_letter"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveWishlistLetterPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SaveWishlistLetterPayload::handOrdinal,
            ByteBufCodecs.VAR_INT, SaveWishlistLetterPayload::themeOrdinal,
            ByteBufCodecs.STRING_UTF8, SaveWishlistLetterPayload::note,
            SaveWishlistLetterPayload::new
    );

    public InteractionHand hand() {
        return handOrdinal == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    public WishlistTheme theme() {
        return WishlistTheme.byOrdinal(themeOrdinal);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
