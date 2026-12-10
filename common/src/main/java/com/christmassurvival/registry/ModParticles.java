package com.christmassurvival.registry;

import net.minecraft.core.particles.SimpleParticleType;

import java.util.function.Supplier;

/** Particle types, filled in by each loader. */
public final class ModParticles {
    /** A big soft puff of banya steam that swells, drifts up and fades. */
    public static Supplier<SimpleParticleType> BANYA_STEAM;
    public static Supplier<SimpleParticleType> BANYA_SMOKE;
    /** A birch or oak leaf knocked off a venik. */
    public static Supplier<SimpleParticleType> VENIK_LEAF;

    private ModParticles() {}

    /** A plain particle type (the vanilla constructor is protected, so subclass it). */
    public static SimpleParticleType simple() {
        return new SimpleParticleType(false) {};
    }
}
