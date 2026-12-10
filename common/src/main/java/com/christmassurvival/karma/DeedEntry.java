package com.christmassurvival.karma;

import net.minecraft.nbt.CompoundTag;

public record DeedEntry(String deedId, int delta, long gameTime, int count) {
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", deedId);
        tag.putInt("delta", delta);
        tag.putLong("time", gameTime);
        tag.putInt("count", count);
        return tag;
    }

    public static DeedEntry load(CompoundTag tag) {
        return new DeedEntry(
                tag.getString("id"),
                tag.getInt("delta"),
                tag.getLong("time"),
                Math.max(1, tag.getInt("count"))
        );
    }

    public String getTranslationKey() {
        return "deed.christmassurvival." + deedId;
    }
}
