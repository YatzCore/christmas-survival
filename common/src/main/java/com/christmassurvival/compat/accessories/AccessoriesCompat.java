package com.christmassurvival.compat.accessories;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.wearable.AccessoriesBridge;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.SantasSackItem;
import com.christmassurvival.wearable.TrinketItem;
import com.christmassurvival.wearable.TrinketPinning;
import com.christmassurvival.wearable.WearableQuery;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The only (non-client) class that touches the Accessories API. It is called solely behind
 * {@code Services.PLATFORM.isModLoaded("accessories")}, so without the mod it is never loaded.
 * Slot membership comes from the {@code accessories:<slot>} item tags shipped in our data.
 */
public final class AccessoriesCompat {
    private AccessoriesCompat() {}

    /** Call once, after the items are registered. */
    public static void init() {
        Accessory accessory = new WearableAccessory();
        for (ModWearables.Ref<?> ref : ModWearables.ALL) {
            Item item = ref.get();
            if (item instanceof TrinketItem || item instanceof SantasSackItem) AccessoriesAPI.registerAccessory(item, accessory);
        }
        WearableQuery.setBridge(new Bridge());
        ChristmasSurvival.LOGGER.info("Accessories detected: festive trinkets and Santa's Sack get Accessories slots");
    }

    private static boolean ours(ItemStack stack) {
        return stack.getItem() instanceof TrinketItem || stack.getItem() instanceof SantasSackItem;
    }

    /** Cursed (Curse of Binding) trinkets cannot be taken out of their slot, except in creative. */
    private static final class WearableAccessory implements Accessory {
        @Override
        public boolean canUnequip(ItemStack stack, SlotReference reference) {
            if (reference.entity() instanceof Player p && p.isCreative()) return true;
            return !TrinketPinning.CURSED.test(stack);
        }
    }

    private static final class Bridge implements AccessoriesBridge {
        @Override
        public boolean isEquipped(LivingEntity entity, Item item) {
            AccessoriesCapability cap = AccessoriesCapability.get(entity);
            return cap != null && cap.isEquipped(item);
        }

        @Override
        public List<ItemStack> equipped(LivingEntity entity) {
            AccessoriesCapability cap = AccessoriesCapability.get(entity);
            if (cap == null) return List.of();
            List<ItemStack> out = new ArrayList<>(2);
            for (SlotEntryReference ref : cap.getEquipped(AccessoriesCompat::ours)) {
                if (!ref.stack().isEmpty()) out.add(ref.stack());
            }
            return out;
        }
    }
}
