package com.christmassurvival.mixin;

import com.christmassurvival.block.PechBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Allows respawning at a Pech stove when a player slept on top of it. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$pechRespawn(boolean keepInventory, DimensionTransition.PostDimensionTransition postTransition,
                                           CallbackInfoReturnable<DimensionTransition> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        BlockPos pos = self.getRespawnPosition();
        if (pos == null || self.server == null) return;
        ServerLevel respawnLevel = self.server.getLevel(self.getRespawnDimension());
        if (respawnLevel == null) return;
        BlockState state = respawnLevel.getBlockState(pos);
        if (!(state.getBlock() instanceof PechBlock)) return;

        float angle = self.getRespawnAngle();
        Vec3 standUp = BedBlock.findStandUpPosition(EntityType.PLAYER, respawnLevel, pos, state.getValue(PechBlock.FACING), angle)
                .orElseGet(() -> Vec3.atBottomCenterOf(pos.above()));
        cir.setReturnValue(new DimensionTransition(respawnLevel, standUp, Vec3.ZERO, angle, 0.0f, postTransition));
    }
}
