package com.christmassurvival.block;

import com.christmassurvival.entity.HockeyPuckEntity;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.sports.IceSportsTeam;
import com.christmassurvival.sports.SportsMatchManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Tile entity anchored at {@link HockeyGoalPartRole#CENTER_BOTTOM} of the 3×2 Team Hockey Goal Net:
 * detects incoming pucks across the full 3-wide × 2-tall cavity, flashes the team goal beacon,
 * blasts the horn, and records Red/Blue points in {@link SportsMatchManager}.
 */
public class HockeyGoalBlockEntity extends BlockEntity {
    private int flashTicks = 0;
    private boolean registeredRinkZone = false;

    public HockeyGoalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOCKEY_GOAL.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HockeyGoalBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (state.getValue(HockeyGoalBlock.ROLE) != HockeyGoalPartRole.CENTER_BOTTOM) return;
        if (!be.registeredRinkZone) {
            com.christmassurvival.sports.RinkZoneTracker.registerGoal(sl, pos);
            be.registeredRinkZone = true;
        }

        if (be.flashTicks > 0) {
            be.flashTicks--;
            if (be.flashTicks == 0) {
                setNetFlashing(sl, pos, state.getValue(HockeyGoalBlock.FACING), false);
            }
        }

        Direction facing = state.getValue(HockeyGoalBlock.FACING);
        Direction right = facing.getClockWise();
        BlockPos minCorner = pos.relative(right, -1);
        BlockPos maxCorner = pos.relative(right, 1).above(1);
        AABB cavity = new AABB(
                Math.min(minCorner.getX(), maxCorner.getX()) + 0.14,
                pos.getY() + 0.02,
                Math.min(minCorner.getZ(), maxCorner.getZ()) + 0.14,
                Math.max(minCorner.getX(), maxCorner.getX()) + 0.86,
                pos.getY() + 1.88,
                Math.max(minCorner.getZ(), maxCorner.getZ()) + 0.86
        );

        List<HockeyPuckEntity> pucks = sl.getEntitiesOfClass(HockeyPuckEntity.class, cavity);
        for (HockeyPuckEntity puck : pucks) {
            if (!puck.canScore()) continue;
            Vec3 v = puck.getDeltaMovement();
            double speed = Math.hypot(v.x, v.z);
            if (speed < 0.03) continue;

            puck.markScored();
            puck.setDeltaMovement(v.x * 0.18, 0.0, v.z * 0.18);
            be.triggerGoal(sl, pos, facing, state.getValue(HockeyGoalBlock.TEAM), puck, speed);
            break;
        }
    }

    private void triggerGoal(ServerLevel sl, BlockPos centerPos, Direction facing, IceSportsTeam goalTeam,
                             HockeyPuckEntity puck, double puckSpeed) {
        this.flashTicks = 100;
        setNetFlashing(sl, centerPos, facing, true);

        sl.playSound(null, centerPos, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 0.90f, 1.12f);
        sl.playSound(null, centerPos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0f, 1.5f);
        sl.sendParticles(ParticleTypes.FIREWORK,
                centerPos.getX() + 0.5, centerPos.getY() + 2.25, centerPos.getZ() + 0.5,
                26, 1.0, 0.45, 1.0, 0.12);

        int kmh = (int) Math.round(puckSpeed * 20.0 * 3.6);
        SportsMatchManager.recordHockeyGoal(sl, centerPos, goalTeam, puck.lastHitterName(), puck.lastHitterTeam(), kmh);
    }

    private static void setNetFlashing(ServerLevel sl, BlockPos centerPos, Direction facing, boolean flashing) {
        for (HockeyGoalPartRole role : HockeyGoalPartRole.values()) {
            BlockPos p = role.offsetFromCenter(centerPos, facing);
            BlockState st = sl.getBlockState(p);
            if (st.getBlock() instanceof HockeyGoalBlock && st.getValue(HockeyGoalBlock.FLASHING) != flashing) {
                sl.setBlock(p, st.setValue(HockeyGoalBlock.FLASHING, flashing), Block.UPDATE_CLIENTS);
            }
        }
    }
}
