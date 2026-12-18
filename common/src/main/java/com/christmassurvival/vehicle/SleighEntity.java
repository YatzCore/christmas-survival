package com.christmassurvival.vehicle;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * A four-seat horse sleigh: the sled's physics with the sleigh's tuning, pulled by one or two tamed horses, donkeys
 * or mules in rigid shafts. It is too heavy to push off with your feet.
 */
public class SleighEntity extends SledEntity {
    /** Seats, unrotated: front bench (left, right), then the higher rear bench (left, right). Seat 0 drives. */
    private static final Vec3[] SEATS = {
            new Vec3(0.35, 0.6, 0.45),
            new Vec3(-0.35, 0.6, 0.45),
            new Vec3(0.35, 0.75, -0.55),
            new Vec3(-0.35, 0.75, -0.55),
    };

    public SleighEntity(EntityType<? extends SleighEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public VehicleTuning tuning() {
        return VehicleTuning.SLEIGH;
    }

    @Override
    protected int seatCount() {
        return 4;
    }

    @Override
    protected Vec3 seatOffset(int index) {
        return SEATS[index < 0 || index >= SEATS.length ? 0 : index];
    }

    @Override
    protected int maxTeam() {
        return HorseTeam.PAIR_MAX_ANIMALS;
    }

    private double reindeerFraction() {
        List<Entity> team = dogEntities();
        int total = Math.min(maxTeam(), team.size());
        if (total <= 0) return 0.0;
        long reindeer = team.stream().limit(total)
                .filter(e -> e instanceof com.christmassurvival.entity.wildlife.WildReindeerEntity)
                .count();
        return (double) reindeer / total;
    }

    @Override
    public float maxUpStep() {
        float base = super.maxUpStep();
        double frac = reindeerFraction();
        return frac > 0.0 ? Math.max(base, (float) (base + 0.25 * frac)) : base;
    }

    @Override
    protected double adjustBumpKeep(double baseKeep) {
        return com.christmassurvival.entity.wildlife.ReindeerRules.stepMomentumKeep(reindeerFraction(), baseKeep);
    }

    @Override
    protected boolean canHitch(Player player, Mob animal) {
        boolean tamed;
        boolean owned;
        if (animal instanceof AbstractHorse horse) {
            tamed = horse.isTamed();
            owned = player.getUUID().equals(horse.getOwnerUUID());
        } else if (animal instanceof com.christmassurvival.entity.wildlife.WildReindeerEntity reindeer) {
            tamed = reindeer.isTamed();
            owned = player.getUUID().equals(reindeer.getOwnerUUID());
        } else {
            return false;
        }
        return SleighRules.canHitch(animal.getType(), tamed, owned, animal.isBaby(), animal.isVehicle());
    }

    @Override
    protected Gangline createGangline() {
        return Gangline.shafts();
    }

    @Override
    protected float teamTurnRate() {
        return HorseTeam.TURN_RATE;
    }

    @Override
    protected double teamPull(double v, Ground g, List<Entity> team, boolean boosting) {
        double[] attrs = team.stream()
                .filter(e -> e instanceof LivingEntity)
                .limit(maxTeam())
                .mapToDouble(e -> ((LivingEntity) e).getAttributeValue(Attributes.MOVEMENT_SPEED))
                .toArray();
        int limited = attrs.length;
        long reindeerCount = team.stream()
                .filter(e -> e instanceof LivingEntity)
                .limit(maxTeam())
                .filter(e -> e instanceof com.christmassurvival.entity.wildlife.WildReindeerEntity)
                .count();
        double reindeerFrac = limited > 0 ? (double) reindeerCount / limited : 0.0;
        int snowLayers = Math.max(
                com.christmassurvival.season.SnowIcePhysics.getSnowLayers(level().getBlockState(blockPosition())),
                com.christmassurvival.season.SnowIcePhysics.getSnowLayers(level().getBlockState(blockPosition().below())));
        return HorseTeam.pull(v, HorseTeam.topSpeed(attrs), g.surface(), g.pitch(), limited,
                teamControls(), boosting, reindeerFrac, snowLayers);
    }

    @Override
    protected void playHopSound() {
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.HORSE_JUMP, SoundSource.NEUTRAL,
                0.45F, 0.92F + random.nextFloat() * 0.12F, false);
    }

    /** Server: hitched horses don't stop to graze mid-run (vanilla's AbstractHorse.aiStep starts eating at random). */
    @Override
    protected void onTeamStep(List<Entity> team, double forward) {
        if (level().isClientSide) return;
        for (Entity e : team) {
            if (e instanceof AbstractHorse horse && horse.isEating()) horse.setEating(false);
        }
    }

    @Override
    protected boolean selfPushAllowed() {
        return false;
    }

    @Override
    protected Item baseItem() {
        return ModVehicles.SLEIGH_ITEM.get();
    }

    private final List<BellRhythm> hoofBeats = new ArrayList<>();

    @Override
    protected BellMelody createBellMelody() {
        return new BellMelody(-3);
    }

    @Override
    protected float bellPitch() {
        return 1.4F;
    }

    /**
     * Client: hitched animals are placed by the sleigh and never walk, so they make no step sounds of their own.
     * Every client (rider or bystander) plays hoof beats from the sleigh's observed speed, one beat per
     * {@link Hooves#stride} blocks per animal, the second animal half a beat behind the first.
     */
    @Override
    protected void tickHooves() {
        double speed = observedVelocity().horizontalDistance();
        Hooves.Gait gait = Hooves.sound(speed);
        List<Entity> team = dogEntities();
        while (hoofBeats.size() < team.size()) {
            BellRhythm r = new BellRhythm();
            if (hoofBeats.size() % 2 == 1) r.advance(BellRhythm.STRIDE / 2);
            hoofBeats.add(r);
        }
        if (gait == null) return;
        double step = Hooves.rhythmStep(speed);
        for (int i = 0; i < team.size(); i++) {
            if (!hoofBeats.get(i).advance(step)) continue;
            Entity animal = team.get(i);
            if (gait == Hooves.Gait.WALK) {
                level().playLocalSound(animal.getX(), animal.getY(), animal.getZ(), SoundEvents.HORSE_STEP,
                        SoundSource.NEUTRAL, 0.25F, 0.9F + random.nextFloat() * 0.2F, false);
            } else {
                level().playLocalSound(animal.getX(), animal.getY(), animal.getZ(), SoundEvents.HORSE_GALLOP,
                        SoundSource.NEUTRAL, 0.3F, 0.9F + random.nextFloat() * 0.2F, false);
            }
        }
    }
}
