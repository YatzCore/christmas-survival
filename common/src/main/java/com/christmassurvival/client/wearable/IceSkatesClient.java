package com.christmassurvival.client.wearable;

import com.christmassurvival.client.vehicle.TrackRenderer;
import com.christmassurvival.wearable.IceSkates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side skating controller, audio, ice-shaving spray, persistent blade tracks, and FOV boost for Ice Skates.
 * Preserves sustained sprinting cleanly across 1–2 layer snow patches and ice seams without vanilla horizontalCollision cancel.
 */
public final class IceSkatesClient {
    private static boolean airborneLeap;
    private static boolean wasOnIce;
    private static boolean activeThisTick;
    private static boolean hadStoredVel;
    private static boolean skateSprintActive;
    private static double prevPosX, prevPosZ;
    private static double storedVx, storedVz;
    private static double intendedVx, intendedVz;
    private static int scrapeCooldown;
    private static double lastGlideSpeed;

    private IceSkatesClient() {}

    /** Runs in LocalPlayer.aiStep right after Input.tick and BEFORE super.aiStep() (jumpFromGround + travel). */
    public static void beforeTravel(LocalPlayer player) {
        activeThisTick = false;
        if (player.isPassenger() || player.getAbilities().flying || player.isInWater() || player.isFallFlying()
                || !IceSkates.isWearing(player)) {
            reset(player.getId());
            return;
        }

        Level level = player.level();
        boolean onGround = player.onGround();
        boolean onIce = onGround && IceSkates.isOnIce(level, player);
        boolean onBlueIce = onIce && IceSkates.isOnBlueIce(level, player);
        boolean onSnow = onGround && !onIce && IceSkates.isOnSnow(level, player);

        if (scrapeCooldown > 0) scrapeCooldown--;

        // Landing from a Skating Leap onto ground
        if (airborneLeap && onGround) {
            airborneLeap = false;
            if (onIce) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_STEP,
                        SoundSource.PLAYERS, 0.35F, 1.55F, false);
                spawnIceShavings(level, player, 10, 0.14);
            }
        }

        Vec3 v = player.getDeltaMovement();
        double vx0 = hadStoredVel ? storedVx : v.x;
        double vz0 = hadStoredVel ? storedVz : v.z;

        if (!onIce && !airborneLeap && !(onSnow && Math.hypot(vx0, vz0) > 0.24)) {
            if (onGround && onSnow && Math.hypot(v.x, v.z) > 0.04) {
                TrackRenderer.recordSkates(level, player.getId(), player.getX(), player.getY(), player.getZ(),
                        player.getYRot(), Math.hypot(v.x, v.z), false, false, false, level.getGameTime());
            } else {
                TrackRenderer.breakSkates(player.getId());
            }
            hadStoredVel = false;
            wasOnIce = false;
            skateSprintActive = false;
            lastGlideSpeed = Math.max(0, lastGlideSpeed * 0.8);
            return;
        }

        float fwdInput = (player.input.up ? 1.0f : 0.0f) - (player.input.down ? 1.0f : 0.0f);
        float strafeInput = (player.input.left ? 1.0f : 0.0f) - (player.input.right ? 1.0f : 0.0f);
        boolean sneaking = player.input.shiftKeyDown;
        boolean jumping = player.input.jumping;
        boolean sprintKey = Minecraft.getInstance().options.keySprint.isDown();
        boolean canHungerSprint = player.getAbilities().mayfly || player.getFoodData().getFoodLevel() > 6;

        skateSprintActive = IceSkates.resolveSprintState(
                skateSprintActive, player.isSprinting(), sprintKey,
                fwdInput, sneaking, player.isUsingItem(), canHungerSprint);

        if (skateSprintActive && !player.isSprinting()) {
            player.setSprinting(true);
        }

        IceSkates.Result r = IceSkates.step(
                vx0, v.y, vz0,
                player.getYRot(),
                fwdInput,
                strafeInput,
                skateSprintActive,
                sneaking,
                jumping,
                onGround,
                onIce,
                onBlueIce,
                onSnow,
                airborneLeap
        );

        activeThisTick = true;
        prevPosX = player.getX();
        prevPosZ = player.getZ();
        intendedVx = r.vx();
        intendedVz = r.vz();
        // Keep a balanced travel velocity so vanilla travel() doesn't overshoot >0.95 b/t while still moving crisply
        player.setDeltaMovement(r.vx() * 0.90, r.vy(), r.vz() * 0.90);
        double speed = Math.hypot(r.vx(), r.vz());
        lastGlideSpeed = speed;
        wasOnIce = onIce;

        if (r.leaped()) {
            airborneLeap = true;
            player.input.jumping = false;
            TrackRenderer.breakSkates(player.getId());
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.25F, 1.85F, false);
            spawnIceShavings(level, player, 12, 0.16);
            return;
        }

        if (onGround && (onIce || onSnow)) {
            TrackRenderer.recordSkates(level, player.getId(), player.getX(), player.getY(), player.getZ(),
                    player.getYRot(), speed, onIce, r.hockeyStop(), r.powerCarve(), level.getGameTime());
        } else {
            TrackRenderer.breakSkates(player.getId());
        }

        if (r.hockeyStop()) {
            if (scrapeCooldown == 0 && speed > 0.08) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.POWDER_SNOW_STEP,
                        SoundSource.PLAYERS, 0.55F, 1.65F, false);
                level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, 0.20F, 1.95F, false);
                scrapeCooldown = 6;
            }
            spawnIceShavings(level, player, 6, 0.18);
            return;
        }

        if (r.powerCarve() || (onIce && speed > 0.30 && r.carveDegrees() > 26.0)) {
            if (scrapeCooldown == 0) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.POWDER_SNOW_STEP,
                        SoundSource.PLAYERS, 0.35F, 1.75F, false);
                scrapeCooldown = 7;
            }
            spawnIceShavings(level, player, r.powerCarve() ? 5 : 3, 0.12);
        } else if (onIce && speed > 0.22) {
            if (scrapeCooldown == 0) {
                int period = speed > 0.58 ? 8 : 12;
                level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_STEP,
                        SoundSource.PLAYERS, 0.16F, 1.45F + (float) Math.min(0.35, speed * 0.4), false);
                scrapeCooldown = period;
            }
            if (player.tickCount % 2 == 0) {
                RandomSource rand = player.getRandom();
                level.addParticle(ParticleTypes.SNOWFLAKE,
                        player.getX() + (rand.nextDouble() - 0.5) * 0.35,
                        player.getY() + 0.06,
                        player.getZ() + (rand.nextDouble() - 0.5) * 0.35,
                        -r.vx() * 0.2, 0.03, -r.vz() * 0.2);
            }
        }
    }

    /**
     * Runs at TAIL of LocalPlayer.aiStep(): ignores minor snow-step collisions so sprinting & glide
     * never cut out on frosted ice patches, only stopping if the player actually hit a solid wall.
     */
    public static void afterTravel(LocalPlayer player) {
        if (!activeThisTick) return;
        activeThisTick = false;
        Vec3 post = player.getDeltaMovement();
        double actualDist = Math.hypot(player.getX() - prevPosX, player.getZ() - prevPosZ);
        double intendedDist = Math.hypot(intendedVx, intendedVz);

        if (IceSkates.isRealWallCollision(player.horizontalCollision, actualDist, intendedDist)) {
            storedVx = post.x;
            storedVz = post.z;
            hadStoredVel = true;
            skateSprintActive = false;
            return;
        }

        if (skateSprintActive && !player.isSprinting()) {
            player.setSprinting(true);
        }
        storedVx = intendedVx;
        storedVz = intendedVz;
        hadStoredVel = true;
        player.setDeltaMovement(intendedVx, post.y, intendedVz);
    }

    private static void reset(int entityId) {
        if (hadStoredVel || wasOnIce || airborneLeap) {
            TrackRenderer.breakSkates(entityId);
        }
        airborneLeap = false;
        wasOnIce = false;
        activeThisTick = false;
        hadStoredVel = false;
        skateSprintActive = false;
        lastGlideSpeed = 0.0;
    }

    /** Subtle smooth FOV boost (up to +9%) while gliding fast on Ice Skates. */
    public static float fovBoost(LocalPlayer player) {
        if (!wasOnIce && !airborneLeap) return 1.0F;
        if (lastGlideSpeed < 0.25) return 1.0F;
        return 1.0F + 0.09F * (float) Math.min(1.0, (lastGlideSpeed - 0.25) / 0.60);
    }

    private static void spawnIceShavings(Level level, LocalPlayer player, int count, double spread) {
        RandomSource rand = player.getRandom();
        BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState());
        Vec3 v = player.getDeltaMovement();
        for (int i = 0; i < count; i++) {
            level.addParticle(i % 3 == 0 ? ParticleTypes.SNOWFLAKE : ice,
                    player.getX() + (rand.nextDouble() - 0.5) * 0.45,
                    player.getY() + 0.08,
                    player.getZ() + (rand.nextDouble() - 0.5) * 0.45,
                    -v.x * 0.25 + (rand.nextDouble() - 0.5) * spread,
                    0.08 + rand.nextDouble() * 0.12,
                    -v.z * 0.25 + (rand.nextDouble() - 0.5) * spread);
        }
    }
}
