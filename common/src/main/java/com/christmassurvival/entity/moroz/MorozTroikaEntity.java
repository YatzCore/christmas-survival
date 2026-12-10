package com.christmassurvival.entity.moroz;

import com.christmassurvival.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * NPC magical Russian troika that ferries Ded Moroz and Snegurochka across snow and sky
 * along the heightmap, playing sleigh bells and leaving snowflake trails. Not player-drivable.
 */
public class MorozTroikaEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_TURN_ARC =
            SynchedEntityData.defineId(MorozTroikaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_GALLOP_SPEED =
            SynchedEntityData.defineId(MorozTroikaEntity.class, EntityDataSerializers.FLOAT);

    public enum TravelPhase {
        APPROACHING,
        STOPPED,
        DEPARTING
    }

    private TravelPhase travelPhase = TravelPhase.STOPPED;
    private Vec3 waypoint = Vec3.ZERO;
    private float clientGallopPhase = 0f;
    private float clientTurnArc = 0f;
    private float prevTurnArc = 0f;

    // Client-side interpolation
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYRot;

    public MorozTroikaEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TURN_ARC, 0.0f);
        builder.define(DATA_GALLOP_SPEED, 0.0f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    public void setTravelTarget(TravelPhase phase, Vec3 target) {
        this.travelPhase = phase;
        this.waypoint = target;
    }

    public TravelPhase getTravelPhase() {
        return travelPhase;
    }

    public boolean isMovingPhase() {
        return travelPhase == TravelPhase.APPROACHING || travelPhase == TravelPhase.DEPARTING;
    }

    public float turnArc(float partialTick) {
        return Mth.lerp(partialTick, prevTurnArc, clientTurnArc);
    }

    public float gallopPhase(float partialTick) {
        return clientGallopPhase + partialTick * getGallopSpeed();
    }

    public float getGallopSpeed() {
        return this.entityData.get(DATA_GALLOP_SPEED);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpSteps = Math.max(steps, 3);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.prevTurnArc = this.clientTurnArc;
            this.clientTurnArc = Mth.lerp(0.25f, this.clientTurnArc, this.entityData.get(DATA_TURN_ARC));
            this.clientGallopPhase += getGallopSpeed();
            if (this.lerpSteps > 0) {
                double d = 1.0 / this.lerpSteps;
                double nx = Mth.lerp(d, getX(), this.lerpX);
                double ny = Mth.lerp(d, getY(), this.lerpY);
                double nz = Mth.lerp(d, getZ(), this.lerpZ);
                float nyRot = Mth.rotLerp((float) d, getYRot(), (float) this.lerpYRot);
                this.lerpSteps--;
                setPos(nx, ny, nz);
                setYRot(nyRot);
            }
            return;
        }

        if (this.travelPhase == TravelPhase.APPROACHING || this.travelPhase == TravelPhase.DEPARTING) {
            Vec3 pos = position();
            double dx = waypoint.x - pos.x;
            double dz = waypoint.z - pos.z;
            double horizDist = Math.hypot(dx, dz);
            double speed = this.travelPhase == TravelPhase.DEPARTING ? 0.52 : 0.42;

            if (horizDist <= speed + 0.15 && this.travelPhase == TravelPhase.APPROACHING) {
                setPos(waypoint.x, targetYAt(waypoint.x, waypoint.z), waypoint.z);
                this.travelPhase = TravelPhase.STOPPED;
                this.entityData.set(DATA_GALLOP_SPEED, 0.0f);
                this.entityData.set(DATA_TURN_ARC, 0.0f);
                return;
            }

            double dirX = dx / Math.max(horizDist, 1e-4);
            double dirZ = dz / Math.max(horizDist, 1e-4);
            double nextX = pos.x + dirX * speed;
            double nextZ = pos.z + dirZ * speed;
            double groundY = targetYAt(nextX, nextZ);
            double nextY = Mth.lerp(0.32, pos.y, groundY);

            float targetYaw = (float) (Mth.atan2(-dirX, dirZ) * Mth.RAD_TO_DEG);
            float yawDiff = Mth.wrapDegrees(targetYaw - getYRot());
            float newYaw = getYRot() + Mth.clamp(yawDiff, -12.0f, 12.0f);
            this.yRotO = getYRot();
            setYRot(newYaw);
            setPos(nextX, nextY, nextZ);

            this.entityData.set(DATA_TURN_ARC, Mth.clamp(yawDiff * 1.5f, -25.0f, 25.0f));
            this.entityData.set(DATA_GALLOP_SPEED, 0.48f);

            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE, nextX, nextY + 0.3, nextZ, 3, 0.8, 0.25, 0.8, 0.03);
                if (this.tickCount % 16 == 0) {
                    this.playSound(ModSounds.SLEIGH_BELLS.get(), 0.9f, 1.0f);
                }
            }
        } else {
            this.entityData.set(DATA_GALLOP_SPEED, 0.0f);
            this.entityData.set(DATA_TURN_ARC, 0.0f);
        }
    }

    private double targetYAt(double x, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int h = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
        return h + 0.12;
    }
}
