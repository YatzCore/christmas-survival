package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.thermal.AirTemperature;
import com.christmassurvival.thermal.GreenhouseHeaterRooms;
import com.christmassurvival.thermal.GreenhouseHeaterRules;
import com.christmassurvival.thermal.GreenhouseManager;
import com.christmassurvival.thermal.RoomScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * Tile entity for the Copper & Cast-Iron Conservatory Heater ({@code greenhouse_heater}):
 * maintains uniform +18°C warmth across an enclosed greenhouse and optionally humidifies nearby farmland.
 */
public class GreenhouseHeaterBlockEntity extends BlockEntity {
    private int fuelTicks = 0;
    private int waterTicks = 0;
    private boolean paused = false;

    @Nullable
    private RoomScan.Result room = null;
    private RoomScan.Seal seal = RoomScan.Seal.LEAKING;
    private float roomC = Float.NaN;

    public GreenhouseHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GREENHOUSE_HEATER.get(), pos, state);
    }

    public boolean addFuel(int ticks) {
        if (ticks <= 0 || fuelTicks >= GreenhouseHeaterRules.MAX_FUEL_TICKS) return false;
        fuelTicks = Math.min(GreenhouseHeaterRules.MAX_FUEL_TICKS, fuelTicks + ticks);
        paused = false;
        syncBlockState();
        setChanged();
        return true;
    }

    public boolean addWater(int ticks) {
        if (ticks <= 0 || waterTicks >= GreenhouseHeaterRules.MAX_WATER_TICKS) return false;
        waterTicks = Math.min(GreenhouseHeaterRules.MAX_WATER_TICKS, waterTicks + ticks);
        syncBlockState();
        setChanged();
        return true;
    }

    public boolean togglePause() {
        paused = !paused;
        syncBlockState();
        setChanged();
        return paused;
    }

    public boolean isLit() {
        return !paused && fuelTicks > 0;
    }

    public boolean isHumid() {
        return waterTicks > 0;
    }

    public boolean isPaused() {
        return paused;
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public int waterTicks() {
        return waterTicks;
    }

    public boolean isSealedRoom() {
        return seal == RoomScan.Seal.SEALED && room != null && room.sealed();
    }

    public float roomC() {
        return roomC;
    }

    public boolean inside(BlockPos pos) {
        if (Float.isNaN(roomC) || !isLit() || room == null || !room.sealed()) return false;
        return room.contains(pos.getX(), pos.getY(), pos.getZ())
                || room.contains(pos.getX(), pos.getY() + 1, pos.getZ());
    }

    private void syncBlockState() {
        if (level == null || level.isClientSide()) return;
        BlockState cur = getBlockState();
        if (!(cur.getBlock() instanceof GreenhouseHeaterBlock)) return;
        boolean shouldLit = isLit();
        boolean shouldHumid = isHumid();
        if (cur.getValue(GreenhouseHeaterBlock.LIT) != shouldLit
                || cur.getValue(GreenhouseHeaterBlock.HUMID) != shouldHumid) {
            level.setBlock(worldPosition, cur
                    .setValue(GreenhouseHeaterBlock.LIT, shouldLit)
                    .setValue(GreenhouseHeaterBlock.HUMID, shouldHumid), Block.UPDATE_CLIENTS);
        }
    }

    private static RoomScan.Cells greenhouseCells(ServerLevel sl) {
        return new RoomScan.Cells() {
            @Override
            public boolean loaded(int x, int y, int z) {
                return sl.isLoaded(new BlockPos(x, y, z));
            }

            @Override
            public boolean conducts(int x, int y, int z) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState st = sl.getBlockState(p);
                if (st.isAir() || st.is(BlockTags.CROPS) || st.is(BlockTags.SAPLINGS) || st.is(BlockTags.LEAVES)) {
                    return true;
                }
                if (st.hasProperty(BlockStateProperties.OPEN) && st.getValue(BlockStateProperties.OPEN)) {
                    return true;
                }
                return st.getCollisionShape(sl, p).isEmpty();
            }
        };
    }

    private void scanRoom(ServerLevel sl) {
        RoomScan.Cells cells = greenhouseCells(sl);
        Direction facing = getBlockState().hasProperty(GreenhouseHeaterBlock.FACING)
                ? getBlockState().getValue(GreenhouseHeaterBlock.FACING)
                : Direction.NORTH;
        BlockPos[] candidates = {
                worldPosition.relative(facing),
                worldPosition.above(),
                worldPosition.relative(facing.getClockWise()),
                worldPosition.relative(facing.getCounterClockWise()),
                worldPosition.relative(facing.getOpposite())
        };
        BlockPos start = null;
        for (BlockPos c : candidates) {
            if (sl.isLoaded(c) && cells.conducts(c.getX(), c.getY(), c.getZ())) {
                start = c;
                break;
            }
        }
        if (start == null) {
            room = null;
            seal = RoomScan.Seal.LEAKING;
        } else {
            room = RoomScan.scan(start.getX(), start.getY(), start.getZ(), cells);
            seal = room.seal;
        }
        GreenhouseHeaterRooms.track(sl, worldPosition);
    }

    private void hydrateNearbyFarmland(ServerLevel sl) {
        int r = GreenhouseHeaterRules.HUMIDIFY_RADIUS;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int moistened = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r + 1) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    cursor.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    BlockState st = sl.getBlockState(cursor);
                    if (st.is(Blocks.FARMLAND) && st.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                        sl.setBlock(cursor, st.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                        moistened++;
                    }
                }
            }
        }
        if (moistened > 0) {
            sl.sendParticles(ParticleTypes.CLOUD,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.02, worldPosition.getZ() + 0.5,
                    2, 0.25, 0.08, 0.25, 0.01);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GreenhouseHeaterBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean dirty = false;
        boolean wasLit = state.getValue(GreenhouseHeaterBlock.LIT);
        boolean wasHumid = state.getValue(GreenhouseHeaterBlock.HUMID);

        if (be.isLit()) {
            be.fuelTicks--;
            if (be.waterTicks > 0) {
                be.waterTicks--;
            }
            dirty = true;
        }

        if (be.isLit() != wasLit || be.isHumid() != wasHumid) {
            be.syncBlockState();
            GreenhouseManager.clear();
            if (!be.isLit() && be.fuelTicks <= 0) {
                sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35f, 1.3f);
            }
        }

        long phase = sl.getGameTime() + (pos.asLong() & 31L);
        if (be.room == null || phase % 40L == 0L) {
            be.scanRoom(sl);
            if (be.isLit() && be.isHumid()) {
                be.hydrateNearbyFarmland(sl);
            }
        }
        if (phase % 20L == 0L) {
            float outside = AirTemperature.outsideC(sl, pos);
            float target = GreenhouseHeaterRules.roomTargetC(outside, be.seal, be.isLit(), be.isHumid());
            float next = GreenhouseHeaterRules.stepRoomC(be.roomC, target);
            if (Float.isNaN(be.roomC) || Math.abs(next - be.roomC) >= 0.05f) {
                be.roomC = next;
                GreenhouseManager.clear();
            }
        }

        if (dirty && sl.getGameTime() % 100L == 0L) {
            be.setChanged();
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl) {
            GreenhouseHeaterRooms.untrack(sl, worldPosition);
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("FuelTicks", fuelTicks);
        tag.putInt("WaterTicks", waterTicks);
        tag.putBoolean("Paused", paused);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuelTicks = Math.max(0, Math.min(GreenhouseHeaterRules.MAX_FUEL_TICKS, tag.getInt("FuelTicks")));
        waterTicks = Math.max(0, Math.min(GreenhouseHeaterRules.MAX_WATER_TICKS, tag.getInt("WaterTicks")));
        paused = tag.getBoolean("Paused");
    }
}
