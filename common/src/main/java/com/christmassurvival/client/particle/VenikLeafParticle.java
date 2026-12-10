package com.christmassurvival.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A small leaf knocked off a venik: it flies out, then tumbles and flutters down. */
public class VenikLeafParticle extends TextureSheetParticle {
    private final float spin;
    private final float swayPhase;

    protected VenikLeafParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        pickSprite(sprites);
        this.xd = vx;
        this.yd = vy + 0.06 + random.nextFloat() * 0.06f;
        this.zd = vz;
        this.gravity = 0.35f;
        this.friction = 0.9f;
        this.lifetime = 30 + random.nextInt(25);
        this.quadSize = 0.07f + random.nextFloat() * 0.05f;
        this.spin = (random.nextFloat() - 0.5f) * 0.5f;
        this.swayPhase = random.nextFloat() * 6.28f;
        this.roll = random.nextFloat() * 6.28f;
        this.oRoll = roll;
        float tint = 0.85f + random.nextFloat() * 0.15f;
        this.rCol = tint;
        this.gCol = tint;
        this.bCol = tint;
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        if (!onGround) {
            roll += spin;
            xd += Math.sin(age * 0.35f + swayPhase) * 0.004;
            zd += Math.cos(age * 0.31f + swayPhase) * 0.004;
            if (yd < -0.05) yd = -0.05;   // leaves flutter, they don't plummet
        }
        if (age > lifetime - 10) alpha = Math.max(0f, (lifetime - age) / 10f);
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
            return new VenikLeafParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
