package com.christmassurvival.compat.accessories;

import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.SantasSackItem;
import com.christmassurvival.wearable.TrinketItem;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import net.minecraft.world.item.Item;

/** Client side of the Accessories compat: our wearables layer draws these, so Accessories must not. */
public final class AccessoriesClientCompat {
    private AccessoriesClientCompat() {}

    public static void init() {
        for (ModWearables.Ref<?> ref : ModWearables.ALL) {
            Item item = ref.get();
            if (item instanceof TrinketItem || item instanceof SantasSackItem) AccessoriesRendererRegistry.registerNoRenderer(item);
        }
    }
}
