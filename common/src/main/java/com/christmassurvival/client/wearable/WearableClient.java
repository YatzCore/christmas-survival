package com.christmassurvival.client.wearable;

import com.christmassurvival.wearable.ModWearables;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jetbrains.annotations.Nullable;

/** Loader-neutral client wiring for the wearables. */
public final class WearableClient {
    private WearableClient() {}

    /** A wearables layer for this renderer, or null if its model is not humanoid. */
    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends LivingEntity> RenderLayer<T, ?> layerFor(LivingEntityRenderer<?, ?> renderer, EntityModelSet models) {
        if (!(renderer.getModel() instanceof HumanoidModel)) return null;
        return (RenderLayer<T, ?>) new WearablesLayer((LivingEntityRenderer) renderer, models);
    }

    /** Dye tint for layer0 of dyeable wearable icons (layer1 is the untinted overlay). */
    public static int itemColor(ItemStack stack, int tintIndex) {
        return tintIndex == 0 ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, 0xFFFFFF)) : -1;
    }

    public static Item[] dyeableItems() {
        return new Item[]{ModWearables.UGLY_SWEATER.get(), ModWearables.KNIT_SCARF.get(),
                ModWearables.MITTENS.get(), ModWearables.JINGLE_COLLAR.get(),
                ModWearables.DOG_WINTER_PARKA.get(), ModWearables.DOG_HUSKY_VEST.get(),
                ModWearables.CAT_KNIT_SWEATER.get(), ModWearables.PAPER_PARTY_CROWN.get()};
    }
}
