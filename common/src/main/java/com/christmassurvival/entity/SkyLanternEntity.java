package com.christmassurvival.entity;

import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Floating warm Paper Sky Lantern released on calm winter nights toward the Northern Lights.
 */
public class SkyLanternEntity extends Entity {
    public static final int MAX_FLIGHT_TICKS = 1800; // 90 seconds

    private int ageTicks = 0;
    private boolean calmNight = true;

    public SkyLanternEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public void setCalmNight(boolean calmNight) {
        this.calmNight = calmNight;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        ageTicks++;

        Level level = level();
        if (level.isClientSide()) {
            if (ageTicks % 3 == 0) {
                level.addParticle(ParticleTypes.FLAME,
                        getX() + (random.nextDouble() - 0.5) * 0.14,
                        getY() + 0.18,
                        getZ() + (random.nextDouble() - 0.5) * 0.14,
                        0.0, 0.008, 0.0);
            }
            if (ageTicks % 5 == 0) {
                level.addParticle(ParticleTypes.END_ROD,
                        getX() + (random.nextDouble() - 0.5) * 0.25,
                        getY() + 0.35,
                        getZ() + (random.nextDouble() - 0.5) * 0.25,
                        0.0, 0.02, 0.0);
            }
            return;
        }

        boolean blizzard = ChristmasSeason.isBlizzardServer();
        long gameTime = level.getGameTime();
        double windX = ChristmasSeason.windDirX(gameTime);
        double windZ = ChristmasSeason.windDirZ(gameTime);

        Vec3 v;
        if (blizzard) {
            v = new Vec3(windX * 0.18 + (random.nextDouble() - 0.5) * 0.06,
                    0.015,
                    windZ * 0.18 + (random.nextDouble() - 0.5) * 0.06);
        } else {
            double swayX = Math.sin((ageTicks + getId() * 13) * 0.06) * 0.012;
            double swayZ = Math.cos((ageTicks + getId() * 7) * 0.05) * 0.012;
            double windScale = calmNight ? 0.014 : 0.032;
            v = new Vec3(windX * windScale + swayX, 0.048, windZ * windScale + swayZ);
        }
        setDeltaMovement(v);
        move(net.minecraft.world.entity.MoverType.SELF, v);

        if ((blizzard && ageTicks > 80) || ageTicks >= MAX_FLIGHT_TICKS || getY() >= level.getMaxBuildHeight() - 4) {
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.35, getZ(), 14, 0.3, 0.3, 0.3, 0.05);
                sl.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.AMBIENT, 0.35f, 1.3f);
            }
            discard();
        }
    }

    public static boolean isCalmNightWeather(WinterWeatherPhase phase) {
        return phase == WinterWeatherPhase.CLEAR || phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ageTicks = tag.getInt("AgeTicks");
        calmNight = !tag.contains("CalmNight") || tag.getBoolean("CalmNight");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("AgeTicks", ageTicks);
        tag.putBoolean("CalmNight", calmNight);
    }
}
