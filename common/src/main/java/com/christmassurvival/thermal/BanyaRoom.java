package com.christmassurvival.thermal;

import com.christmassurvival.block.BanyaBenchBlock;
import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.UshatBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The world side of {@link RoomScan}: which blocks let steam through. Anything a body can pass through does (air,
 * torches, signs, water), as do open doors, trapdoors and gates and the banya's own furniture (the stove, the benches
 * and the tub stand inside the room). Everything with a collision box seals: walls, glass, panes, slabs and stairs
 * (so a stair roof holds), and every closed door. Used on both sides: the server for the heat, the client for the
 * steam you see.
 */
public final class BanyaRoom {
    private BanyaRoom() {}

    public static boolean conducts(Level level, BlockPos pos, BlockState st) {
        if (com.christmassurvival.block.GarlandLightNodeBlock.isOpen(st)) return true;
        Block b = st.getBlock();
        if (b instanceof KamenkaBlock || b instanceof BanyaBenchBlock || b instanceof UshatBlock) return true;
        if (isOpening(st)) return true;
        return st.getCollisionShape(level, pos).isEmpty();
    }

    /** An open door, trapdoor or fence gate. */
    public static boolean isOpening(BlockState st) {
        Block b = st.getBlock();
        return (b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock)
                && st.hasProperty(BlockStateProperties.OPEN) && st.getValue(BlockStateProperties.OPEN);
    }

    /** The room around a stove. Never loads a chunk: cells in unloaded chunks count as openings. */
    public static RoomScan.Result scan(Level level, BlockPos stove) {
        return scan(level, stove, RoomScan.RADIUS, RoomScan.DOWN, RoomScan.UP, RoomScan.CAP);
    }

    /** The same fill in another box (a stove-heated house is bigger than a banya). */
    public static RoomScan.Result scan(Level level, BlockPos stove, int radius, int down, int up, int cap) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        return RoomScan.scan(stove.getX(), stove.getY(), stove.getZ(), new RoomScan.Cells() {
            @Override
            public boolean loaded(int x, int y, int z) {
                return level.isLoaded(m.set(x, y, z));
            }

            @Override
            public boolean conducts(int x, int y, int z) {
                m.set(x, y, z);
                return BanyaRoom.conducts(level, m, level.getBlockState(m));
            }

            @Override
            public boolean opening(int x, int y, int z) {
                return isOpening(level.getBlockState(m.set(x, y, z)));
            }
        }, radius, down, up, cap);
    }
}
