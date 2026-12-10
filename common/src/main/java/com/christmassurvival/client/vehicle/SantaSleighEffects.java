package com.christmassurvival.client.vehicle;

import com.christmassurvival.vehicle.SantaSleighEntity;
import com.christmassurvival.vehicle.SantaSleighPhysics;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side stardust summon/dismiss bursts, golden flight trails (or crimson coal-ember sparks for Naughty/War
 * Criminal pilots), and reindeer hoof sparkles for Santa's Flying Sleigh.
 */
public final class SantaSleighEffects {
    private SantaSleighEffects() {}

    public static void tick(SantaSleighEntity sleigh) {
        Level level = sleigh.level();
        RandomSource r = sleigh.getRandom();
        boolean naughty = sleigh.isNaughtyPilot();

        // Summon / Dismiss stardust burst + festive chime arpeggio
        if (sleigh.consumeSummonCue()) {
            spawnSummonBurst(sleigh, level, r, naughty, true);
        } else if (sleigh.consumeDismissCue()) {
            spawnSummonBurst(sleigh, level, r, naughty, false);
        }

        Vec3 v = sleigh.observedVelocity();
        double speed = v.horizontalDistance();
        boolean airborne = !sleigh.effectGrounded();
        boolean turbo = sleigh.isBoosting();
        float summon = sleigh.summonProgress(1f);

        if (!airborne && speed < 0.08) return;

        double yawRad = Math.toRadians(sleigh.getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);

        // 1. Shimmering runner stardust (or Naughty crimson coal-embers) trailing behind both golden runners
        int runnerParticles = turbo ? 4 : (airborne ? 2 : 1);
        if (sleigh.tickCount % (turbo ? 1 : 2) == 0) {
            ParticleOptions primary = naughty ? ParticleTypes.FLAME : ParticleTypes.END_ROD;
            ParticleOptions secondary = naughty ? ParticleTypes.SMOKE : ParticleTypes.SNOWFLAKE;
            for (int i = 0; i < runnerParticles; i++) {
                double side = (i % 2 == 0 ? 1.0 : -1.0) * 0.72;
                double px = sleigh.getX() - fx * 1.45 + rx * side + (r.nextDouble() - 0.5) * 0.15;
                double py = sleigh.getY() + 0.15 + (r.nextDouble() - 0.5) * 0.15;
                double pz = sleigh.getZ() - fz * 1.45 + rz * side + (r.nextDouble() - 0.5) * 0.15;
                level.addParticle(i % 2 == 0 ? primary : secondary, px, py, pz,
                        -v.x * 0.25 + (r.nextDouble() - 0.5) * 0.03,
                        -0.01 + (r.nextDouble() - 0.5) * 0.02,
                        -v.z * 0.25 + (r.nextDouble() - 0.5) * 0.03);
            }
        }

        // 2. Reindeer hoof stardust sparkles in flight
        if (summon > 0.6f && airborne && sleigh.tickCount % (turbo ? 2 : 4) == 0) {
            int deerIdx = sleigh.tickCount % 5;
            float[] tf = SantaSleighPhysics.reindeerTransform(deerIdx, sleigh.turnArc(1f), sleigh.bodyPitch(1f), summon);
            double wx = sleigh.getX() + fx * tf[2] + rx * (-tf[0]);
            double wy = sleigh.getY() + tf[1] + 0.15;
            double wz = sleigh.getZ() + fz * tf[2] + rz * (-tf[0]);
            level.addParticle(naughty ? ParticleTypes.SMOKE : ParticleTypes.END_ROD,
                    wx, wy, wz, -v.x * 0.15, -0.02, -v.z * 0.15);
        }
    }

    private static void spawnSummonBurst(SantaSleighEntity sleigh, Level level, RandomSource r, boolean naughty, boolean summoning) {
        level.playLocalSound(sleigh.getX(), sleigh.getY() + 0.8, sleigh.getZ(),
                naughty ? SoundEvents.FIRECHARGE_USE : SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.NEUTRAL, 0.75F, summoning ? 1.25F : 0.85F, false);
        if (!naughty) {
            level.playLocalSound(sleigh.getX(), sleigh.getY() + 0.8, sleigh.getZ(),
                    SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.45F, summoning ? 1.5F : 1.0F, false);
        }

        double yawRad = Math.toRadians(sleigh.getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);
        ParticleOptions p = naughty ? ParticleTypes.FLAME : ParticleTypes.END_ROD;

        for (int i = 0; i < 5; i++) {
            float[] tf = SantaSleighPhysics.reindeerTransform(i, 0f, 0f, 1f);
            double cx = sleigh.getX() + fx * tf[2] + rx * (-tf[0]);
            double cy = sleigh.getY() + 0.9;
            double cz = sleigh.getZ() + fz * tf[2] + rz * (-tf[0]);
            for (int k = 0; k < 7; k++) {
                level.addParticle(k % 2 == 0 ? p : ParticleTypes.SNOWFLAKE,
                        cx + (r.nextDouble() - 0.5) * 0.9,
                        cy + (r.nextDouble() - 0.5) * 0.8,
                        cz + (r.nextDouble() - 0.5) * 0.9,
                        (r.nextDouble() - 0.5) * 0.08,
                        0.04 + r.nextDouble() * 0.06,
                        (r.nextDouble() - 0.5) * 0.08);
            }
        }
    }
}
