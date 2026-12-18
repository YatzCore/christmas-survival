package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.sculpt.PresetPaint;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.christmassurvival.block.WinterSculptureBlock.*;

public final class PresetSculptureBlockEntity extends BlockEntity {
    private PresetPaint paint = PresetPaint.EMPTY;
    private final ArrayDeque<PresetPaint> history = new ArrayDeque<>();
    private UUID editor;

    public PresetSculptureBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRESET_SCULPTURE.get(), pos, state);
    }

    public PresetPaint paint() { return paint; }

    // Anchor owns history. Every part keeps the immutable paint so mining any cell drops a complete design.
    private List<PresetSculptureBlockEntity> parts(ServerPlayer player) {
        BlockState state = getBlockState();
        Part part = state.getValue(SIZE);
        if (part.size() != Size.LARGE) return List.of(this);
        var facing = state.getValue(FACING);
        var anchor = worldPosition.subtract(part.offset(facing));
        var cells = new ArrayList<PresetSculptureBlockEntity>(8);
        for (Part other : Part.values()) {
            if (other.size() != Size.LARGE) continue;
            var pos = anchor.offset(other.offset(facing));
            if (!level.isLoaded(pos) || (player != null && (!level.mayInteract(player, pos)
                    || !level.getWorldBorder().isWithinBounds(pos)))
                    || level.getBlockState(pos) != state.setValue(SIZE, other)
                    || !(level.getBlockEntity(pos) instanceof PresetSculptureBlockEntity cell)) return List.of();
            cells.add(cell);
        }
        return cells;
    }

    public boolean edit(ServerPlayer player, PresetPaint next) {
        if (next == paint) return false;
        var cells = parts(player);
        if (cells.isEmpty()) return false;
        var root = cells.getFirst();
        if (!player.getUUID().equals(root.editor)) root.history.clear();
        root.editor = player.getUUID();
        if (root.history.size() >= 24) root.history.removeFirst();
        root.history.addLast(root.paint);
        cells.forEach(cell -> cell.update(next));
        return true;
    }

    public boolean undo(ServerPlayer player) {
        var cells = parts(player);
        if (cells.isEmpty()) return false;
        var root = cells.getFirst();
        if (!player.getUUID().equals(root.editor) || root.history.isEmpty()) return false;
        var previous = root.history.removeLast();
        cells.forEach(cell -> cell.update(previous));
        return true;
    }

    public void restore(PresetPaint colors) {
        if (colors != PresetPaint.EMPTY) parts(null).forEach(cell -> cell.update(colors));
    }

    private void update(PresetPaint next) {
        paint = next;
        var state = getBlockState();
        var changed = state.setValue(PAINTED, next != PresetPaint.EMPTY);
        if (state != changed) level.setBlock(worldPosition, changed, Block.UPDATE_CLIENTS);
        setChanged();
        level.sendBlockUpdated(worldPosition, state, changed, Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        paint.save(tag);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        paint = PresetPaint.read(tag, getBlockState().getValue(MOTIF));
        editor = null;
        history.clear();
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
