package com.christmassurvival.delivery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/** Signed Wishlist Letter payload attached to {@link com.christmassurvival.item.WishlistLetterItem}. */
public record WishlistData(UUID authorUuid, String authorName, String themeId, String note, boolean signed) {
    public static final Codec<WishlistData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            UUIDUtil.CODEC.fieldOf("author").forGetter(WishlistData::authorUuid),
            Codec.STRING.fieldOf("name").forGetter(WishlistData::authorName),
            Codec.STRING.fieldOf("theme").forGetter(WishlistData::themeId),
            Codec.STRING.fieldOf("note").forGetter(WishlistData::note),
            Codec.BOOL.fieldOf("signed").forGetter(WishlistData::signed)
    ).apply(inst, WishlistData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WishlistData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, WishlistData::authorUuid,
            ByteBufCodecs.STRING_UTF8, WishlistData::authorName,
            ByteBufCodecs.STRING_UTF8, WishlistData::themeId,
            ByteBufCodecs.STRING_UTF8, WishlistData::note,
            ByteBufCodecs.BOOL, WishlistData::signed,
            WishlistData::new
    );

    public WishlistTheme theme() {
        return WishlistTheme.byId(themeId);
    }
}
