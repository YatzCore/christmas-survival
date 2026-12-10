package com.christmassurvival.mixin;

import com.christmassurvival.fishing.CookedWinterFishItem;
import com.christmassurvival.fishing.WinterFishItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Preserves caught winter fish species, weight, trophy flag, and angler name when cooked in a Furnace,
 * Smoker, Campfire, or Pech Stove, scaling food nutrition & portion count accordingly.
 */
@Mixin(AbstractCookingRecipe.class)
public abstract class AbstractCookingRecipeMixin {
    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/SingleRecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"), cancellable = true)
    private void christmassurvival$preserveFishWeightOnCook(SingleRecipeInput input, HolderLookup.Provider registries,
                                                        CallbackInfoReturnable<ItemStack> cir) {
        ItemStack out = cir.getReturnValue();
        if (!out.isEmpty()
                && out.getItem() instanceof CookedWinterFishItem cookedItem
                && input.item().getItem() instanceof WinterFishItem) {
            cir.setReturnValue(CookedWinterFishItem.applyFromRawFish(out, input.item(), cookedItem.isCured()));
        }
    }
}
