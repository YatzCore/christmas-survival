package com.christmassurvival.entity;

import com.christmassurvival.block.BanyaBenchBlock;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An invisible seat on a banya bench (polok). It exists only while someone sits on it and vanishes as soon as the
 * sitter stands up or the bench is broken.
 */
public class SeatEntity extends Entity {
    /** The seat sits this far below the bench top so a riding player's hips rest on the boards. */
    private static final double SINK = 0.1;

    public SeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Seats {@code player} on the bench at {@code pos}; false if it is taken or the player can't sit. */
    public static boolean sit(Level level, BlockPos pos, double benchTop, Player player) {
        if (player.isPassenger() || player.isShiftKeyDown() || ModEntities.SEAT == null) return false;
        if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) return false;
        SeatEntity seat = new SeatEntity(ModEntities.SEAT.get(), level);
        seat.setPos(pos.getX() + 0.5, pos.getY() + benchTop - SINK, pos.getZ() + 0.5);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BanyaBenchBlock) {
            seat.setYRot(state.getValue(BanyaBenchBlock.FACING).toYRot());
        } else if (state.getBlock() instanceof com.christmassurvival.fishing.IceStoolBlock) {
            seat.setYRot(state.getValue(com.christmassurvival.fishing.IceStoolBlock.FACING).toYRot());
        }
        if (!level.addFreshEntity(seat)) return false;
        if (!player.startRiding(seat)) {
            seat.discard();
            return false;
        }
        return true;
    }

    /** The bench block this seat stands on. */
    public BlockPos benchPos() {
        return BlockPos.containing(getX(), getY() + SINK, getZ());
    }

    /** Height of the bench top the sitter rests on. */
    public double benchTop() {
        return getY() + SINK;
    }

    public static boolean isSeatBlock(BlockState state) {
        return state.getBlock() instanceof BanyaBenchBlock
                || state.getBlock() instanceof com.christmassurvival.fishing.IceStoolBlock;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (getPassengers().isEmpty() || !isSeatBlock(level().getBlockState(benchPos()))) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return Vec3.ZERO;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    /** Stand up beside the bench (front first), never into a low ceiling; on top of the bench as a last resort. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos bench = benchPos();
        BlockState state = level().getBlockState(bench);
        Direction front = state.getBlock() instanceof BanyaBenchBlock ? state.getValue(BanyaBenchBlock.FACING)
                : (state.getBlock() instanceof com.christmassurvival.fishing.IceStoolBlock ? state.getValue(com.christmassurvival.fishing.IceStoolBlock.FACING) : Direction.NORTH);
        for (Direction d : new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
            BlockPos side = bench.relative(d);
            for (BlockPos p : new BlockPos[]{side, side.below()}) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), p, true);
                if (spot != null) return spot;
            }
        }
        Vec3 top = new Vec3(getX(), benchTop(), getZ());
        if (DismountHelper.canDismountTo(level(), passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(top))) {
            return top;
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
