package com.christmassurvival.client.vehicle;

import com.christmassurvival.vehicle.SledEntity;
import com.christmassurvival.vehicle.SledTuning;
import com.christmassurvival.vehicle.Surface;
import com.christmassurvival.vehicle.VehicleTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Client ride effects for every sled & sleigh this client sees: runner hiss, snow spray, outer-runner drift
 * rooster-tails, diegetic drift-ready & boost bursts, sparks, tracks, team sprint puffs, rider wind streaks,
 * landing puffs, and crash bursts. Pure curves are static for unit testing. No HUD clutter, no camera shake.
 */
public final class SledEffects implements SledEntity.ClientEffects {
    public static final SledEffects INSTANCE = new SledEffects();
    private static final double WIND_SPEED = 0.8;

    private SledEffects() {}

    /** Runner hiss volume: silent below 0.02 blocks/tick and on soil, stone and water; 0.8 from 1.2 up. */
    public static float hissVolume(double speed, Surface surface) {
        if (speed < 0.02 || surface == Surface.HARD || surface == Surface.SOIL || surface == Surface.WATER) return 0f;
        return (float) (0.8 * Math.min(speed / 1.2, 1));
    }

    /** Runner hiss pitch: low and soft on snow, bright on ice; rises a little with speed. */
    public static float hissPitch(Surface surface, double speed) {
        double rise = 0.3 * Math.min(speed, 1);
        return switch (surface) {
            case ICE, BLUE_ICE -> (float) (1.0 + rise);
            case SNOW, POWDER -> (float) (0.7 + rise);
            default -> 1f;
        };
    }

    /** Field-of-view multiplier at this speed (before the FOV Effects slider): up to +10% at 1.6 blocks/tick. */
    public static float fovBoost(double speed) {
        return (float) (1 + 0.10 * Math.min(speed / 1.6, 1));
    }

    /** Per-sled client state, kept on the entity. */
    private static final class State {
        SledSoundInstance hiss;
        int whooshCooldown;
        boolean fast;
    }

    @Override
    public void tick(SledEntity sled) {
        Minecraft mc = Minecraft.getInstance();
        State st = sled.effectState() instanceof State s ? s : new State();
        sled.setEffectState(st);
        if (st.hiss == null && !sled.isRemoved()) {
            st.hiss = new SledSoundInstance(sled);
            mc.getSoundManager().play(st.hiss);
        }
        if (st.whooshCooldown > 0) st.whooshCooldown--;

        if (sled instanceof com.christmassurvival.vehicle.SantaSleighEntity santa) {
            SantaSleighEffects.tick(santa);
        }

        Level level = sled.level();
        RandomSource r = sled.getRandom();
        Vec3 v = sled.observedVelocity();
        double speed = v.horizontalDistance();
        VehicleTuning tuning = sled.tuning();
        double halfLength = tuning.length() / 2.0;
        double halfWidth = tuning.width() / 2.0;
        double yaw = Math.toRadians(sled.getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double y = sled.getY() + 0.05;

        // Diegetic drift-ready cue: crisp snow crunch + snowflake glint when carve boost is primed.
        if (sled.consumeDriftReadyCue()) {
            level.playLocalSound(sled.getX(), sled.getY() + 0.3, sled.getZ(), SoundEvents.POWDER_SNOW_STEP,
                    SoundSource.PLAYERS, 0.55F, 1.45F, false);
            for (int i = 0; i < 6; i++) {
                level.addParticle(ParticleTypes.SNOWFLAKE,
                        sled.getX() - fx * halfLength + (r.nextDouble() - 0.5) * tuning.width(),
                        y + 0.15 + r.nextDouble() * 0.2,
                        sled.getZ() - fz * halfLength + (r.nextDouble() - 0.5) * tuning.width(),
                        -v.x * 0.25, 0.08 + r.nextDouble() * 0.06, -v.z * 0.25);
            }
        }

        // Diegetic carve-exit boost burst: snow plume + crisp whoosh.
        if (sled.consumeDriftBoostCue()) {
            level.playLocalSound(sled.getX(), sled.getY() + 0.3, sled.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.35F, 1.5F, false);
            BlockParticleOption burst = new BlockParticleOption(ParticleTypes.BLOCK, groundOrSnow(sled));
            for (int i = 0; i < 16; i++) {
                double spread = (r.nextDouble() - 0.5) * tuning.width();
                level.addParticle(burst,
                        sled.getX() - fx * halfLength + rx * spread,
                        y + 0.1,
                        sled.getZ() - fz * halfLength + rz * spread,
                        -fx * (0.25 + r.nextDouble() * 0.2) + rx * spread * 0.2,
                        0.12 + r.nextDouble() * 0.14,
                        -fz * (0.25 + r.nextDouble() * 0.2) + rz * spread * 0.2);
            }
        }

        boolean rider = mc.player != null && sled.hasPassenger(mc.player);
        if (rider) wind(sled, st, v, speed);

        // Energetic snow puffs behind hitched dogs/horses while boosting (Mush / Gallop Spur).
        if (sled.isBoosting() && speed > 0.15 && sled.tickCount % 2 == 0) {
            for (Entity animal : sled.dogEntities()) {
                level.addParticle(ParticleTypes.SNOWFLAKE,
                        animal.getX() + (r.nextDouble() - 0.5) * 0.4,
                        animal.getY() + 0.15,
                        animal.getZ() + (r.nextDouble() - 0.5) * 0.4,
                        -v.x * 0.25, 0.06, -v.z * 0.25);
            }
        }

        if (!sled.effectGrounded() || speed < 0.02) {
            TrackRenderer.recordVehicle(sled, 0.0, 0.0);
            return;
        }

        double velYawAll = Math.atan2(-v.x, v.z);
        double signedSlipAll = Mth.wrapDegrees(Math.toDegrees(yaw - velYawAll));
        if (signedSlipAll > 90) signedSlipAll -= 180;
        if (signedSlipAll < -90) signedSlipAll += 180;
        TrackRenderer.recordVehicle(sled, speed, Math.abs(signedSlipAll));

        Surface surface = sled.effectSurface();
        switch (surface) {
            case SNOW, POWDER, SOIL -> {
                double velYaw = Math.atan2(-v.x, v.z);
                double signedSlip = Mth.wrapDegrees(Math.toDegrees(yaw - velYaw));
                if (signedSlip > 90) signedSlip -= 180;
                if (signedSlip < -90) signedSlip += 180;
                double slip = Math.abs(signedSlip);
                boolean brake = sled.getInput().back() || sled.getInput().brake();
                int n = Mth.ceil(speed * 6 + Math.toRadians(slip) * 14 + (brake ? 5 : 0));
                if (surface == Surface.POWDER) n *= 3;
                BlockParticleOption spray = new BlockParticleOption(ParticleTypes.BLOCK, groundOrSnow(sled));
                for (int i = 0; i < Math.min(n, 64); i++) {
                    double side = r.nextBoolean() ? 1 : -1;
                    double along = (r.nextDouble() - 0.5) * 2 * halfLength;
                    double px = sled.getX() + fx * along + rx * side * halfWidth;
                    double pz = sled.getZ() + fz * along + rz * side * halfWidth;
                    level.addParticle(spray, px, y, pz,
                            -v.x * 0.3 + rx * side * 0.08 * r.nextDouble(),
                            0.08 + r.nextDouble() * 0.15,
                            -v.z * 0.3 + rz * side * 0.08 * r.nextDouble());
                }
                // Rooster-tail fan off the outer rear runner during a snow drift!
                if (slip >= 12.0 && speed >= SledTuning.DRIFT_MIN_SPEED && surface.isSnowy()) {
                    double outerSide = signedSlip >= 0 ? -1.0 : 1.0;
                    int tailCount = Mth.clamp((int) (slip / 6.0), 2, 8);
                    for (int i = 0; i < tailCount; i++) {
                        double px = sled.getX() - fx * (halfLength * 0.7) + rx * outerSide * halfWidth;
                        double pz = sled.getZ() - fz * (halfLength * 0.7) + rz * outerSide * halfWidth;
                        level.addParticle(spray, px, y + 0.08, pz,
                                -v.x * 0.35 + rx * outerSide * (0.14 + r.nextDouble() * 0.12),
                                0.14 + r.nextDouble() * 0.16,
                                -v.z * 0.35 + rz * outerSide * (0.14 + r.nextDouble() * 0.12));
                    }
                    if (sled.driftCharge() >= SledTuning.DRIFT_BOOST_THRESHOLD && sled.tickCount % 2 == 0) {
                        level.addParticle(ParticleTypes.SNOWFLAKE,
                                sled.getX() - fx * halfLength + rx * outerSide * halfWidth,
                                y + 0.18,
                                sled.getZ() - fz * halfLength + rz * outerSide * halfWidth,
                                -v.x * 0.2 + rx * outerSide * 0.1, 0.10, -v.z * 0.2 + rz * outerSide * 0.1);
                    }
                }
            }
            case ICE, BLUE_ICE -> {
                int n = 1 + r.nextInt(2) + (Math.abs(sled.slipAngle()) >= 12f ? 3 : 0);
                for (int i = 0; i < n; i++) {
                    level.addParticle(ParticleTypes.SNOWFLAKE, sled.getX() + (r.nextDouble() - 0.5) * tuning.width(), y + 0.1,
                            sled.getZ() + (r.nextDouble() - 0.5) * tuning.width(), -v.x * 0.2, 0.04, -v.z * 0.2);
                }
            }
            case HARD -> {
                for (int side = -1; side <= 1; side += 2) {
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, sled.getX() + rx * side * halfWidth - fx * halfLength * 0.5,
                            y, sled.getZ() + rz * side * halfWidth - fz * halfLength * 0.5, -v.x * 0.5, 0.05, -v.z * 0.5);
                }
                if (sled.tickCount % 6 == 0) {
                    level.playLocalSound(sled.getX(), sled.getY(), sled.getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.NEUTRAL,
                            0.2F, 0.9F + r.nextFloat() * 0.2F, false);
                }
            }
            default -> {}
        }
    }

    /** The rider's own wind: a whoosh when the sled gets fast, and snow streaks rushing past. */
    private static void wind(SledEntity sled, State st, Vec3 v, double speed) {
        boolean fast = speed > WIND_SPEED || sled.state().driftBoostTicks > 0;
        if (fast && !st.fast && st.whooshCooldown == 0) {
            sled.level().playLocalSound(sled.getX(), sled.getY(), sled.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS,
                    0.15F, 1.2F, false);
            st.whooshCooldown = 60;
        }
        st.fast = fast;
        if (!fast || speed < 0.05) return;
        RandomSource r = sled.getRandom();
        Vec3 ahead = v.normalize().scale(2);
        for (int i = 0; i < 2; i++) {
            sled.level().addParticle(ParticleTypes.SNOWFLAKE,
                    sled.getX() + ahead.x + (r.nextDouble() - 0.5) * 2, sled.getY() + 1 + r.nextDouble(),
                    sled.getZ() + ahead.z + (r.nextDouble() - 0.5) * 2, -v.x, 0, -v.z);
        }
    }

    @Override
    public void land(SledEntity sled, double impactSpeed) {
        BlockState state = groundOrSnow(sled);
        RandomSource r = sled.getRandom();
        sled.level().playLocalSound(sled.getX(), sled.getY(), sled.getZ(), state.getSoundType().getBreakSound(),
                SoundSource.NEUTRAL, (float) Math.min(1, 0.3 + impactSpeed), 0.8F, false);
        int n = Mth.clamp(Mth.ceil(impactSpeed * 30), 4, 40);
        BlockParticleOption puff = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, s = 0.1 + r.nextDouble() * 0.15 * (1 + impactSpeed);
            sled.level().addParticle(puff, sled.getX(), sled.getY() + 0.1, sled.getZ(), Math.cos(a) * s, 0.1 + r.nextDouble() * 0.2, Math.sin(a) * s);
        }
    }

    @Override
    public void crash(SledEntity sled) {
        RandomSource r = sled.getRandom();
        BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        for (int i = 0; i < 40; i++) {
            sled.level().addParticle(snow, sled.getX() + (r.nextDouble() - 0.5), sled.getY() + 0.3 + r.nextDouble() * 0.5,
                    sled.getZ() + (r.nextDouble() - 0.5), (r.nextDouble() - 0.5) * 0.6, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.6);
        }
        sled.level().playLocalSound(sled.getX(), sled.getY(), sled.getZ(), SoundEvents.SNOW_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F, false);
    }

    private static BlockState groundOrSnow(SledEntity sled) {
        BlockState state = sled.effectGroundState();
        return state == null || state.isAir() ? Blocks.SNOW_BLOCK.defaultBlockState() : state;
    }
}
