package com.christmassurvival.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * A big, soft puff of banya steam: fades in, swells and drifts upward, then thins out. It collides with blocks,
 * so it gathers under the ceiling the way real steam does.
 */
public class BanyaSteamParticle extends TextureSheetParticle {
    private float maxAlpha;
    private float startSize;
    private final float spin;

    protected BanyaSteamParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        this(level, x, y, z, vx, vy, vz, sprites, false);
    }

    /** {@code smoke}: the grey, slow, thicker smoke of a black banya instead of white steam. */
    protected BanyaSteamParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites,
                                 boolean smoke) {
        super(level, x, y, z);
        pickSprite(sprites);
        this.xd = vx * 0.6 + (random.nextFloat() - 0.5f) * 0.012f;
        this.yd = Math.abs(vy) * 0.4 + 0.006 + random.nextFloat() * 0.01f;
        this.zd = vz * 0.6 + (random.nextFloat() - 0.5f) * 0.012f;
        this.gravity = -0.006f;
        this.friction = 0.94f;
        this.hasPhysics = true;
        this.lifetime = 60 + random.nextInt(40);
        this.startSize = 0.18f + random.nextFloat() * 0.2f;
        this.quadSize = startSize;
        // The particle shader throws away anything under 10% opacity, so a puff must be well above that to show
        this.maxAlpha = 0.32f + random.nextFloat() * 0.12f;
        this.alpha = 0f;
        float shade = 0.9f + random.nextFloat() * 0.1f;
        this.rCol = shade;
        this.gCol = shade;
        this.bCol = shade * 0.98f;
        if (smoke) {
            float grey = 0.32f + random.nextFloat() * 0.12f;
            this.rCol = grey;
            this.gCol = grey * 0.97f;
            this.bCol = grey * 0.95f;
            this.lifetime = 90 + random.nextInt(60);
            this.yd *= 0.5;
            this.startSize = 0.3f + random.nextFloat() * 0.25f;
            this.quadSize = startSize;
            this.maxAlpha = 0.28f + random.nextFloat() * 0.1f;
        }
        this.roll = random.nextFloat() * Mth.TWO_PI;
        this.oRoll = roll;
        this.spin = (random.nextFloat() - 0.5f) * 0.02f;
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) age / lifetime;
        alpha = maxAlpha * (t < 0.15f ? t / 0.15f : t > 0.55f ? Math.max(0f, (1f - t) / 0.45f) : 1f);
        quadSize = startSize * (1f + 1.6f * t);
        oRoll = roll;
        roll += spin;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new BanyaSteamParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }

    public static class SmokeProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public SmokeProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new BanyaSteamParticle(level, x, y, z, vx, vy, vz, sprites, true);
        }
    }
}
