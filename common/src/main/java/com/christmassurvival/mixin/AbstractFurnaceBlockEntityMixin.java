package com.christmassurvival.mixin;

import com.christmassurvival.item.CursedCoalItem;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void christmassurvival$checkCursedCoalFuel(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace, CallbackInfo ci) {
        ItemStack fuel = furnace.getItem(1);
        ItemStack input = furnace.getItem(0);
        if (!fuel.isEmpty() && fuel.is(ModItems.CURSED_COAL.get()) && !input.isEmpty()) {
            // Consume 1 cursed coal and detonate the furnace!
            fuel.shrink(1);
            CursedCoalItem.detonateFurnace(level, pos);
            ci.cancel();
        }
    }
}
