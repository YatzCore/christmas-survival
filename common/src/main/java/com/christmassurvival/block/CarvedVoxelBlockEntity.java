package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.sculpt.VoxelGrid;
import com.christmassurvival.sculpt.SculpturePaint;
import com.christmassurvival.sculpt.Pigment;
import com.christmassurvival.sculpt.CarvedShape;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;

/**
 * Holds a 16x16x16 carved voxel grid for Complex-mode pixel sculpting, caching both
 * exposed faces and an exact collision shape. Undo belongs to the most recent editor only.
 */
public class CarvedVoxelBlockEntity extends BlockEntity {
    public static final String TAG_VOXELS = "Voxels";

    private record Edit(VoxelGrid grid, SculpturePaint paint) {}
    private final ArrayDeque<Edit> history = new ArrayDeque<>();
    private SculpturePaint paint = SculpturePaint.EMPTY;
    private UUID editor;
    private final VoxelGrid[] adjacent = new VoxelGrid[6];
    private VoxelGrid grid = new VoxelGrid(true);
    private List<VoxelGrid.FaceQuad> cachedQuads = null;
    private VoxelShape cachedShape = Shapes.block();

    public CarvedVoxelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARVED_VOXEL.get(), pos, state);
    }

    public VoxelGrid grid() {
        return grid;
    }

    public void setGrid(VoxelGrid next) {
        setCarving(next, SculpturePaint.EMPTY);
    }

    public SculpturePaint paint() {
        return paint;
    }

    public void setCarving(VoxelGrid next, SculpturePaint colors) {
        history.clear();
        editor = null;
        update(next, colors);
    }

    public void stroke(UUID player, VoxelGrid mask, VoxelGrid next) {
        remember(player);
        update(next, paint.apply(mask, Pigment.CLEAR));
    }

    public boolean paint(UUID player, VoxelGrid mask, Pigment color) {
        var next = paint.apply(mask, color);
        if (next == paint) return false;
        remember(player);
        update(grid, next);
        return true;
    }

    private void remember(UUID player) {
        if (!player.equals(editor)) history.clear();
        editor = player;
        if (history.size() >= 24) history.removeFirst();
        history.addLast(new Edit(grid, paint));
    }

    public boolean undo(UUID player) {
        if (!player.equals(editor) || history.isEmpty()) return false;
        Edit edit = history.removeLast();
        update(edit.grid(), edit.paint());
        return true;
    }

    private void update(VoxelGrid next, SculpturePaint colors) {
        boolean reshaped = next != grid;
        grid = next;
        paint = colors;
        cachedQuads = null;
        if (reshaped) cachedShape = CarvedShape.of(next);
        if (level != null && !level.isClientSide()) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
            if (reshaped) level.getLightEngine().checkBlock(worldPosition);
        }
    }

    public List<VoxelGrid.FaceQuad> quads() {
        // Grids are replaced on edit, so references invalidate shared faces without remeshing every frame.
        if (level != null) for (Direction side : Direction.values()) {
            BlockPos pos = worldPosition.relative(side);
            VoxelGrid other = level.getBlockState(pos).is(getBlockState().getBlock())
                    && level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be ? be.grid : null;
            if (adjacent[side.ordinal()] != other) {
                adjacent[side.ordinal()] = other;
                cachedQuads = null;
            }
        }
        if (cachedQuads == null) cachedQuads = grid.buildGreedyQuads(adjacent, paint);
        return cachedQuads;
    }

    public List<VoxelGrid.FaceQuad> preview(SculpturePaint colors) {
        return grid.buildGreedyQuads(adjacent, colors);
    }

    public VoxelShape shape() {
        return cachedShape;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveCarving(tag);
    }

    public void saveCarving(CompoundTag tag) {
        tag.putLongArray(TAG_VOXELS, grid.rawCopy());
        paint.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        history.clear();
        editor = null;
        grid = readGrid(tag);
        paint = SculpturePaint.read(tag, grid);
        cachedShape = CarvedShape.of(grid);
        cachedQuads = null;
    }

    public static VoxelGrid readGrid(CompoundTag tag) {
        long[] data = tag.getLongArray(TAG_VOXELS);
        if (data.length != VoxelGrid.WORDS) return new VoxelGrid(true);
        VoxelGrid grid = VoxelGrid.fromRaw(data);
        return grid.isEmpty() ? new VoxelGrid(true) : grid;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
