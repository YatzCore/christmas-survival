package com.christmassurvival.vehicle;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Player-built three-abreast Russian Troika sleigh pulled by up to three tamed horses, donkeys, or mules.
 */
public class TroikaEntity extends SleighEntity {
    private final List<BellRhythm> troikaHoofBeats = new ArrayList<>();

    public TroikaEntity(EntityType<? extends TroikaEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int maxTeam() {
        return HorseTeam.MAX_ANIMALS;
    }

    @Override
    protected Gangline createGangline() {
        return Gangline.troika();
    }

    @Override
    protected Item baseItem() {
        return ModVehicles.TROIKA_ITEM.get();
    }

    @Override
    protected float bellPitch() {
        return 1.55F;
    }

    @Override
    protected void tickHooves() {
        double speed = observedVelocity().horizontalDistance();
        Hooves.Gait gait = Hooves.sound(speed);
        List<Entity> team = dogEntities();
        while (troikaHoofBeats.size() < team.size()) {
            BellRhythm r = new BellRhythm();
            r.advance((BellRhythm.STRIDE / 3.0) * troikaHoofBeats.size());
            troikaHoofBeats.add(r);
        }
        if (gait == null) return;
        double step = Hooves.rhythmStep(speed);
        for (int i = 0; i < team.size(); i++) {
            if (!troikaHoofBeats.get(i).advance(step)) continue;
            Entity animal = team.get(i);
            if (gait == Hooves.Gait.WALK) {
                level().playLocalSound(animal.getX(), animal.getY(), animal.getZ(), SoundEvents.HORSE_STEP,
                        SoundSource.NEUTRAL, 0.25F, 0.88F + random.nextFloat() * 0.22F, false);
            } else {
                level().playLocalSound(animal.getX(), animal.getY(), animal.getZ(), SoundEvents.HORSE_GALLOP,
                        SoundSource.NEUTRAL, 0.32F, 0.90F + random.nextFloat() * 0.22F, false);
            }
        }
    }
}
