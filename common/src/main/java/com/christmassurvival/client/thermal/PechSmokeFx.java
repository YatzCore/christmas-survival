package com.christmassurvival.client.thermal;

import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.block.PechPart;
import com.christmassurvival.thermal.ChimneyTrace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The stove's smoke, as you see it. With a good draught it climbs the chimney and leaves at the chimney's top (only
 * once the chimney has warmed up: a cold flue smokes into the room for a few seconds after lighting, longer for a tall
 * chimney). Without a chimney under a roof, or with a capped one, smoke curls out of the mouth and gathers under the
 * ceiling. Flames flicker in the mouth and the fire crackles.
 */
public final class PechSmokeFx {
    private PechSmokeFx() {}

    private static final double VIEW_SQR = 96 * 96;

    public static void tick(Level level, BlockPos pos, BlockState state, PechBlockEntity be) {
        niches(level, pos, state, be);
        if (!state.getValue(PechBlock.LIT)) {
            be.fxLitSince = -1;
            return;
        }
        long now = level.getGameTime();
        if (be.fxLitSince < 0 || now < be.fxLitSince) be.fxLitSince = now;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > VIEW_SQR) return;
        ParticleStatus ps = mc.options.particles().get();
        if (be.fxTrace == null || now - be.fxScanTick >= 40 || now < be.fxScanTick) {
            be.fxTrace = PechBlockEntity.trace(level, pos, state);
            be.fxScanTick = now;
        }
        ChimneyTrace.Result t = be.fxTrace;
        RandomSource r = level.random;
        Direction f = state.getValue(PechBlock.FACING);
        int thin = ps == ParticleStatus.DECREASED ? 2 : ps == ParticleStatus.MINIMAL ? 4 : 1;

        boolean warm = now - be.fxLitSince >= 40L + t.length() * 6L;
        if (t.draught().good && warm) {
            // Out of the chimney top (or straight up from the flue in the open)
            if (r.nextInt(4 * thin) == 0) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                        t.exitX() + 0.5 + (r.nextDouble() - 0.5) * 0.3, t.exitY() + 1.02, t.exitZ() + 0.5 + (r.nextDouble() - 0.5) * 0.3,
                        (r.nextDouble() - 0.5) * 0.01, 0.06, (r.nextDouble() - 0.5) * 0.01);
            }
            if (r.nextInt(10 * thin) == 0) {
                level.addParticle(ParticleTypes.SMOKE, t.exitX() + 0.5, t.exitY() + 1.02, t.exitZ() + 0.5, 0, 0.05, 0);
            }
        } else {
            // Smoke into the room: out of the mouth, and out of an open flue under the roof
            boolean smoky = !t.draught().good;
            if (r.nextInt((smoky ? 3 : 7) * thin) == 0) {
                Vec3 m = at(pos, f, 16 + (r.nextDouble() - 0.5) * 10, 14.5, -1.5);
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, m.x, m.y, m.z,
                        f.getStepX() * 0.012, 0.025, f.getStepZ() * 0.012);
            }
            if (t.draught() == ChimneyTrace.Draught.NONE && r.nextInt(5 * thin) == 0) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, t.exitX() + 0.5, t.exitY() + 1.02, t.exitZ() + 0.5, 0, 0.04, 0);
            }
        }
        // The fire in the mouth
        if (r.nextInt(5 * thin) == 0) {
            Vec3 fl = at(pos, f, 16 + (r.nextDouble() - 0.5) * 8, 6.5, 9 + r.nextDouble() * 3);
            level.addParticle(r.nextInt(4) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, fl.x, fl.y, fl.z, 0, 0.004, 0);
        }
        if (r.nextInt(12 * thin) == 0) {
            Vec3 m = at(pos, f, 16 + (r.nextDouble() - 0.5) * 8, 13.5, 1);
            level.addParticle(ParticleTypes.SMOKE, m.x, m.y, m.z, 0, 0.01, 0);
        }
        if (r.nextInt(70) == 0) {
            Vec3 m = at(pos, f, 16, 8, 4);
            level.playLocalSound(m.x, m.y, m.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.7f, 0.8f + r.nextFloat() * 0.4f, false);
        }
    }

    /** Steam curling out of a niche while wet felt or fruit dries in it. */
    private static void niches(Level level, BlockPos pos, BlockState state, PechBlockEntity be) {
        if (be.heat() < PechBlockEntity.NICHE_MIN_HEAT) return;
        RandomSource r = level.random;
        if (r.nextInt(6) != 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > 32 * 32) return;
        Direction f = state.getValue(PechBlock.FACING);
        for (int n = 0; n < PechBlockEntity.NICHES; n++) {
            int slot = PechBlockEntity.NICHE + n;
            if (be.items().get(slot).isEmpty() || be.done(slot)) continue;
            double x = n == 0 ? 32.6 : -0.6;
            Vec3 p = at(pos, f, x, 9 + r.nextDouble() * 3, 21 + r.nextDouble() * 6);
            int[] s = PechPart.sideStep(f.getStepX(), f.getStepZ());
            double out = n == 0 ? -0.01 : 0.01;   // away from the stove's side
            level.addParticle(ParticleTypes.CLOUD, p.x, p.y, p.z, s[0] * out, 0.02, s[1] * out);
        }
    }

    /**
     * A point given in stove pixels (32 x 32 x 32, x across from the right side to the left as seen from the front,
     * z from the front face backwards) as world coordinates.
     */
    public static Vec3 at(BlockPos controller, Direction f, double x, double y, double z) {
        int[] s = PechPart.sideStep(f.getStepX(), f.getStepZ());
        double u = (24 - x) / 16.0, v = (z - 8) / 16.0;
        return new Vec3(controller.getX() + 0.5 + s[0] * u - f.getStepX() * v, controller.getY() + y / 16.0,
                controller.getZ() + 0.5 + s[1] * u - f.getStepZ() * v);
    }
}
