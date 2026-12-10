package com.christmassurvival.client.vehicle;

import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** The runner hiss: the minecart rolling loop, following the sled, louder and higher with speed (see {@link SledEffects}). */
public class SledSoundInstance extends AbstractTickableSoundInstance {
    private final SledEntity sled;

    public SledSoundInstance(SledEntity sled) {
        super(SoundEvents.MINECART_RIDING, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.sled = sled;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0F;
        this.pitch = 0.7F;
        this.x = sled.getX();
        this.y = sled.getY();
        this.z = sled.getZ();
    }

    @Override
    public boolean canPlaySound() {
        return !sled.isSilent();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (sled.isRemoved()) {
            stop();
            return;
        }
        x = sled.getX();
        y = sled.getY();
        z = sled.getZ();
        double speed = sled.observedVelocity().horizontalDistance();
        float target = sled.effectGrounded() && sled.level().tickRateManager().runsNormally()
                ? SledEffects.hissVolume(speed, sled.effectSurface()) : 0F;
        volume += (target - volume) * 0.3F;
        if (target > 0) pitch = SledEffects.hissPitch(sled.effectSurface(), speed);
    }
}
