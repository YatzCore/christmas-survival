package com.christmassurvival.wearable;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class WearableTags {
    public static final TagKey<Item> FESTIVE = TagKey.create(Registries.ITEM, ChristmasSurvival.id("festive_wearables"));
    public static final TagKey<Item> FROSTY = TagKey.create(Registries.ITEM, ChristmasSurvival.id("frosty_wearables"));
    public static final TagKey<Item> STENCILS = TagKey.create(Registries.ITEM, ChristmasSurvival.id("sweater_stencils"));
    public static final TagKey<Item> PINNABLE_ARMOR = TagKey.create(Registries.ITEM, ChristmasSurvival.id("pinnable_armor"));

    private WearableTags() {}
}
