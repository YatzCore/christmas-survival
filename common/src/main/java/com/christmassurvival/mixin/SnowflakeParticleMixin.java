package com.christmassurvival.mixin;

import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SnowflakeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives snowflake particles true 3D multi-vector wind physics:
 * - Distinct wind speeds & fall angles per weather mode (Calm -> Light Snow -> Heavy Snow -> Blizzard).
 * - Dynamic shifting storm front + local 3D spatial vortex shear + altitude shear so blizzard snow
 *   whips in chaotic, swirling cross-currents & sudden updraft eddies instead of rigid parallel lines.
 */
@Mixin(SnowflakeParticle.class)
public abstract class SnowflakeParticleMixin extends TextureSheetParticle {
    @Unique
    private float christmassurvival$swirlPhase;
    @Unique
    private float christmassurvival$speedScale = 1.0f;
    @Unique
    private float christmassurvival$angleBias = 0.0f;
    @Unique
    private boolean christmassurvival$lastSkyExposed = true;

    protected SnowflakeParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void christmassurvival$initWindSnowflake(ClientLevel level, double x, double y, double z,
                                                 double xSpeed, double ySpeed, double zSpeed,
                                                 SpriteSet sprites, CallbackInfo ci) {
        if (!ChristmasSeason.isClientActive() || level.dimension() != Level.OVERWORLD) return;
        float wind = ChristmasSeason.getClientWindIntensity();
        if (wind <= 0.015f && ChristmasSeason.getClientSnowRate() <= 0.02f) return;

        this.christmassurvival$swirlPhase = this.random.nextFloat() * 6.2831855f;
        this.christmassurvival$speedScale = 0.80f + this.random.nextFloat() * 0.44f;
        // Per-flake directional shear bias (wider chaotic spread during fierce blizzards!)
        this.christmassurvival$angleBias = (this.random.nextFloat() - 0.5f) * (0.22f + wind * 0.65f);

        // Distinct vertical floatiness per mode (Calm floats like feathers; Blizzard whips hard & flat)
        this.gravity = Math.max(0.018f, 0.075f - wind * 0.050f);
        this.lifetime = Math.min(150, (int) (this.lifetime * (1.35f + wind * 1.25f)));

        double baseAngle = Math.atan2(ChristmasSeason.getClientWindDirZ(), ChristmasSeason.getClientWindDirX())
                + this.christmassurvival$angleBias;
        double initSpeed = ChristmasSeason.getClientWindSpeed() * this.christmassurvival$speedScale;
        this.xd = Math.cos(baseAngle) * initSpeed;
        this.zd = Math.sin(baseAngle) * initSpeed;
        this.yd = -(0.020 + wind * 0.068) * (0.75 + this.random.nextDouble() * 0.50);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void christmassurvival$applyLiveWind(CallbackInfo ci) {
        if (this.onGround || !ChristmasSeason.isClientActive() || this.level.dimension() != Level.OVERWORLD) return;

        float wind = ChristmasSeason.getClientWindIntensity();
        if (wind <= 0.015f && ChristmasSeason.getClientSnowRate() <= 0.02f) return;

        // Re-check sky exposure every 4 ticks so sheltered flakes settle softly while doorway blow-ins drift in
        if ((this.age & 3) == 0) {
            this.christmassurvival$lastSkyExposed = this.level.canSeeSky(BlockPos.containing(this.x, this.y, this.z));
        }

        float exposureScale = this.christmassurvival$lastSkyExposed ? 1.0f : 0.28f;
        double gt = this.level.getGameTime();

        // 1. Live global storm direction + 3D spatial vortex deflection + altitude shear!
        double macroAngle = Math.atan2(ChristmasSeason.getClientWindDirZ(), ChristmasSeason.getClientWindDirX());
        double spatialEddy = Math.sin(this.x * 0.085 + gt * 0.032) * Math.cos(this.z * 0.085 - gt * 0.026)
                * (0.14 + wind * 0.78);
        double altitudeShear = Math.sin(this.y * 0.13 + gt * 0.022) * (wind * wind * 0.42);
        double localAngle = macroAngle + this.christmassurvival$angleBias + (spatialEddy + altitudeShear) * exposureScale;

        // 2. Mode-differentiated speed with gust surges & spatial speed pockets
        double pocketBoost = 0.85 + 0.30 * Math.sin(this.x * 0.06 - this.z * 0.06 + gt * 0.045);
        double targetSpeed = ChristmasSeason.getClientWindSpeed() * this.christmassurvival$speedScale * pocketBoost * exposureScale;

        // 3. Organic swirling eddy & vertical blizzard updraft/downdraft turbulence
        double dirX = Math.cos(localAngle);
        double dirZ = Math.sin(localAngle);
        double swirl = Math.sin(this.age * (0.14 + wind * 0.18) + this.christmassurvival$swirlPhase)
                * (0.018 + wind * 0.095) * exposureScale;
        double updraft = (Math.cos(this.age * 0.21 + this.christmassurvival$swirlPhase) * 0.035
                + Math.sin(this.x * 0.10 + this.z * 0.10 + gt * 0.05) * 0.045)
                * (wind * wind) * exposureScale;

        double targetVx = dirX * targetSpeed - dirZ * swirl;
        double targetVz = dirZ * targetSpeed + dirX * swirl;
        double targetVy = -(0.020 + wind * 0.068) + updraft;

        // Continuously drive velocity (overcoming vanilla's 0.95x per-tick damping!)
        double accel = 0.22 + wind * 0.32;
        this.xd += (targetVx - this.xd) * accel;
        this.zd += (targetVz - this.zd) * accel;
        this.yd += (targetVy - this.yd) * 0.20;
        if (!this.christmassurvival$lastSkyExposed && wind > 0.35f) {
            // Settle & clear flakes that slip under eaves instead of streaming deep into sealed rooms
            this.age += 2;
        }
    }
}
