package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BedBlock.class)
public abstract class BedBlockMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"))
    private void christmassurvival$onEvictSleepingVillager(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && state.getValue(BedBlock.OCCUPIED)) {
            BlockPos headPos = state.getValue(BedBlock.PART) == BedPart.HEAD
                    ? pos
                    : pos.relative(state.getValue(BedBlock.FACING));
            boolean hasSleepingVillager = !level.getEntitiesOfClass(
                    Villager.class,
                    new AABB(headPos).inflate(1.5),
                    Villager::isSleeping
            ).isEmpty();
            if (hasSleepingVillager) {
                SurveillanceTracker.onVillagerEvicted(serverPlayer);
            }
        }
    }
}
