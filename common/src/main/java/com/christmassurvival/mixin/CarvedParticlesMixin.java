package com.christmassurvival.mixin;

import com.christmassurvival.block.CarvedVoxelBlock;
import com.christmassurvival.block.CarvedVoxelBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class CarvedParticlesMixin {
    // Vanilla creates at least eight particles per collision box, even for one isolated pixel.
    @Inject(method = "destroy", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$chips(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!(state.getBlock() instanceof CarvedVoxelBlock)) return;
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be)) return;
        ci.cancel();
        var grid = be.grid();
        int remaining = grid.filledCount();
        int samples = Math.min(40, remaining);
        var chip = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int y = 0; y < 16 && samples > 0; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            if (!grid.get(x, y, z) || level.random.nextInt(remaining--) >= samples) continue;
            samples--;
            double u = (x + .5) / 16, v = (y + .5) / 16, w = (z + .5) / 16;
            level.addParticle(chip, pos.getX() + u, pos.getY() + v, pos.getZ() + w, u - .5, v - .5, w - .5);
        }
    }
}
