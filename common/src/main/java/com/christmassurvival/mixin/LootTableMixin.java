package com.christmassurvival.mixin;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @Shadow @Final private java.util.Optional<ResourceLocation> randomSequence;

    /** Snowy village houses may hold mittens, a scarf or a sweater stencil (vanilla tables carry their id here). */
    @Inject(method = "fill", at = @At("TAIL"))
    private void christmassurvival$addSnowyWearables(Container container, LootParams params, long seed, CallbackInfo ci) {
        if (randomSequence.isEmpty() || !randomSequence.get().equals(com.christmassurvival.wearable.WearableLoot.SNOWY_HOUSE_CHEST)) return;
        RandomSource rand = RandomSource.create(seed ^ 0x3C8527L);
        ItemStack wearable = com.christmassurvival.wearable.WearableLoot.snowyChestRoll(rand);
        if (wearable == null) return;
        List<Integer> emptySlots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).isEmpty()) emptySlots.add(i);
        }
        if (!emptySlots.isEmpty()) container.setItem(emptySlots.get(rand.nextInt(emptySlots.size())), wearable);
    }

    @Inject(method = "fill", at = @At("TAIL"))
    private void christmassurvival$addSeasonalChestTreats(Container container, LootParams params, long seed, CallbackInfo ci) {
        // Structures have their own themed finds (village sweets, fishermen's tackle, igloo clothes, dungeon coal...)
        if (com.christmassurvival.config.ModConfig.get().modChestLoot && randomSequence.isPresent()
                && com.christmassurvival.world.StructureLoot.addTo(randomSequence.get(), container, seed)) return;
        if (!ChristmasSeason.isPerksActive()) return;
        if (container.getContainerSize() < 9) return; // Target dungeon/village/structure chests & barrels

        RandomSource rand = RandomSource.create(seed ^ 0x5A17A12L);
        if (rand.nextFloat() >= 0.25f) return;

        List<Integer> emptySlots = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).isEmpty()) {
                emptySlots.add(i);
            }
        }
        if (emptySlots.isEmpty()) return;

        int slot = emptySlots.get(rand.nextInt(emptySlots.size()));
        ItemStack treat = rand.nextFloat() < 0.65f
                ? new ItemStack(ModItems.CANDY_CANE.get(), 1 + rand.nextInt(3))
                : new ItemStack(ModItems.FESTIVE_SAPLING.get(), 1);
        container.setItem(slot, treat);
    }
}
